"""Аналитика аккаунтов и сообществ, процедурный вариант без классов."""
import heapq
import json
from datetime import datetime, timedelta, timezone
from pathlib import Path

DATA_DIR = Path(__file__).parent / 'data'
TOP_K = 3                # сколько лучших постов выводить
MIN_POSTS_IN_SLOT = 2    # если в ячейке один пост, ей не верим
MSK = timezone(timedelta(hours=3))
WEEKDAYS = ['пн', 'вт', 'ср', 'чт', 'пт', 'сб', 'вс']


def normalize_post(raw: dict) -> dict:
    """Приводит запись вк или телеграма к одному виду."""
    if raw['platform'] == 'vk':
        # вк отдает дату как unix time, переводим в московское время
        published = datetime.fromtimestamp(raw['date'], MSK)
        # у старых постов вк не отдает просмотры, тогда их нет и у нас
        views = raw.get('views')
        return {'page': raw['page'], 'post_id': raw['id'],
                'published': published.replace(tzinfo=None),
                'likes': raw['likes']['count'],
                'comments': raw['comments']['count'],
                'reposts': raw['reposts']['count'],
                'views': views['count'] if views else None,
                'reach': raw.get('reach')}
    # в телеграме охвата нет, у чужого канала его не узнать
    return {'page': raw['page'], 'post_id': raw['id'],
            'published': datetime.fromisoformat(raw['date']),
            'likes': raw['reactions'], 'comments': raw['replies'],
            'reposts': raw['forwards'], 'views': raw['views'],
            'reach': None}


def deduplicate(posts: list) -> list:
    """Убирает повторы: api иногда отдает один пост дважды, оставляем первый."""
    seen = set()
    unique = []
    for post in posts:
        key = (post['page'], post['post_id'])
        if key not in seen:
            seen.add(key)
            unique.append(post)
    return unique


def reactions(post: dict) -> int:
    """Сумма лайков, комментариев и репостов."""
    return post['likes'] + post['comments'] + post['reposts']


def post_er(post: dict, followers: int) -> float:
    """ER одного поста в процентах от подписчиков."""
    return reactions(post) / followers * 100


def page_metrics(posts: list, followers: int) -> dict:
    """Считает показатели страницы за один проход по постам."""
    likes = comments = 0
    er_sum = er_view_sum = err_sum = 0.0
    view_posts = reach_posts = 0
    for post in posts:
        likes += post['likes']
        comments += post['comments']
        er_sum += post_er(post, followers)
        # ER view и ERR считаем только там, где есть просмотры и охват
        if post['views']:
            er_view_sum += reactions(post) / post['views'] * 100
            view_posts += 1
        if post['reach']:
            err_sum += reactions(post) / post['reach'] * 100
            reach_posts += 1
    n = len(posts)
    return {'posts': n, 'er': er_sum / n,
            'er_view': er_view_sum / view_posts if view_posts else None,
            'err': err_sum / reach_posts if reach_posts else None,
            'lr': likes / followers / n * 100,
            'tr': comments / followers / n * 100}


def top_posts(posts: list, followers: int, k: int) -> list:
    """Лучшие k постов по ER, куча из k штук вместо сортировки всего списка."""
    return heapq.nlargest(k, posts, key=lambda p: post_er(p, followers))


def best_time(posts: list, followers: int):
    """Ячейка день недели и час с самым высоким средним ER."""
    # таблица 7 на 24, в ячейке сумма ER и число постов
    sums = [[0.0] * 24 for _ in range(7)]
    counts = [[0] * 24 for _ in range(7)]
    for post in posts:
        day, hour = post['published'].weekday(), post['published'].hour
        sums[day][hour] += post_er(post, followers)
        counts[day][hour] += 1
    best = None
    for day in range(7):
        for hour in range(24):
            if counts[day][hour] >= MIN_POSTS_IN_SLOT:
                avg = sums[day][hour] / counts[day][hour]
                if best is None or avg > best[2]:
                    best = (day, hour, avg, counts[day][hour])
    return best


def follower_change(snapshots: list):
    """Подписчики на начало и конец периода, прирост и спад."""
    # по новой странице снимков может еще не быть
    if not snapshots:
        return None
    # смотрим разницу между соседними снимками, плюс в прирост, минус в спад
    snapshots = sorted(snapshots, key=lambda s: s['date'])
    gain = loss = 0
    for prev, cur in zip(snapshots, snapshots[1:]):
        delta = cur['count'] - prev['count']
        if delta > 0:
            gain += delta
        else:
            loss += delta
    return snapshots[0]['count'], snapshots[-1]['count'], gain, loss


def percent(value, digits: int = 2) -> str:
    """Значение в процентах или 'нет данных', если посчитать нельзя."""
    return f'{value:.{digits}f} %' if value is not None else 'нет данных'


def print_page(page: str, page_posts: list, page_snaps: list) -> None:
    """Печатает отчет по одной странице."""
    change = follower_change(page_snaps)
    if change is None:
        print(f'\nСтраница {page}: нет снимков подписчиков, '
              'показатели не считаются')
        return
    first, last, gain, loss = change
    # для ER берем число подписчиков на конец периода
    if last == 0:
        print(f'\nСтраница {page}: подписчиков 0, показатели не считаются')
        return
    m = page_metrics(page_posts, last)
    print(f'\nСтраница {page}: подписчики {first} -> {last} '
          f'(прирост +{gain}, спад {loss})')
    print(f'  Публикаций: {m["posts"]}, ER = {percent(m["er"])}, '
          f'ER view = {percent(m["er_view"])}, ERR = {percent(m["err"])}')
    print(f'  LR = {percent(m["lr"])}, TR = {percent(m["tr"], 3)}')
    top = top_posts(page_posts, last, TOP_K)
    print('  Лучшие публикации: ' + ', '.join(
        f'№{p["post_id"]} ({post_er(p, last):.2f} %)' for p in top))
    best = best_time(page_posts, last)
    if best:
        day, hour, avg, cnt = best
        print(f'  Лучшее время: {WEEKDAYS[day]} {hour}:00, '
              f'средний ER {avg:.2f} % ({cnt} публ.)')


def main() -> None:
    """Читает данные и печатает отчет по каждой странице."""
    raw_posts = json.loads((DATA_DIR / 'posts.json').read_text('utf-8'))
    snapshots = json.loads((DATA_DIR / 'followers.json').read_text('utf-8'))
    posts = deduplicate([normalize_post(r) for r in raw_posts])
    print(f'Загружено публикаций: {len(raw_posts)}, '
          f'удалено повторов: {len(raw_posts) - len(posts)}')
    # раскладываем посты по страницам
    pages = {}
    for post in posts:
        pages.setdefault(post['page'], []).append(post)
    for page, page_posts in pages.items():
        print_page(page, page_posts,
                   [s for s in snapshots if s['page'] == page])


if __name__ == '__main__':
    main()
