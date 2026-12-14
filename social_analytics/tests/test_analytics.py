"""Тесты процедурной версии: по одному сценарию на функцию плюс запуск целиком."""
import json
from datetime import datetime
from pathlib import Path

import pytest

import analytics

EXPECTED = Path(__file__).parent / 'expected_output.txt'


def vk_raw(post_id=1, **changes):
    # запись в том виде, как ее отдает api вконтакте
    raw = {'platform': 'vk', 'page': 'cafe_vk', 'id': post_id,
           'date': 1791279000, 'likes': {'count': 40},
           'comments': {'count': 5}, 'reposts': {'count': 5},
           'views': {'count': 500}, 'reach': 1000}
    raw.update(changes)
    return raw


def tg_raw(post_id=1, **changes):
    raw = {'platform': 'telegram', 'page': 'rival_tg', 'id': post_id,
           'date': '2026-10-06T12:30', 'reactions': 20, 'replies': 10,
           'forwards': 0, 'views': 300}
    raw.update(changes)
    return raw


def post(post_id=1, page='p', published=datetime(2026, 10, 5, 10, 0),
         likes=40, comments=5, reposts=5, views=500, reach=None):
    # пост уже в общем виде, как после normalize_post
    return {'page': page, 'post_id': post_id, 'published': published,
            'likes': likes, 'comments': comments, 'reposts': reposts,
            'views': views, 'reach': reach}


# --- приведение к одному виду ---

def test_normalize_vk():
    p = analytics.normalize_post(vk_raw())
    assert p['published'] == datetime(2026, 10, 6, 12, 30)
    assert (p['likes'], p['comments'], p['reposts']) == (40, 5, 5)
    assert (p['views'], p['reach']) == (500, 1000)


def test_normalize_telegram():
    p = analytics.normalize_post(tg_raw())
    assert p['published'] == datetime(2026, 10, 6, 12, 30)
    assert (p['likes'], p['comments'], p['reposts']) == (20, 10, 0)
    assert p['reach'] is None


def test_normalize_vk_without_views():
    # у старых постов вк не отдает поле views
    raw = vk_raw()
    del raw['views']
    assert analytics.normalize_post(raw)['views'] is None


# --- повторы ---

def test_deduplicate_keeps_first():
    posts = [post(1, likes=1), post(2), post(1, likes=99)]
    unique = analytics.deduplicate(posts)
    assert [p['post_id'] for p in unique] == [1, 2]
    assert unique[0]['likes'] == 1


def test_deduplicate_same_id_other_page():
    posts = [post(1, page='a'), post(1, page='b')]
    assert len(analytics.deduplicate(posts)) == 2


# --- показатели ---

def test_post_er():
    assert analytics.post_er(post(), 1000) == pytest.approx(5.0)


def test_page_metrics_values():
    # считали вручную: ER (5 + 3) / 2, LR 60 / 1000 / 2, TR 15 / 1000 / 2
    posts = [post(1, views=500, reach=1000),
             post(2, likes=20, comments=10, reposts=0, views=300)]
    m = analytics.page_metrics(posts, 1000)
    assert m['posts'] == 2
    assert m['er'] == pytest.approx(4.0)
    assert m['er_view'] == pytest.approx(10.0)
    assert m['err'] == pytest.approx(5.0)
    assert m['lr'] == pytest.approx(3.0)
    assert m['tr'] == pytest.approx(0.75)


def test_err_without_reach():
    m = analytics.page_metrics([post(1), post(2)], 1000)
    assert m['err'] is None


def test_er_view_skips_post_without_views():
    posts = [post(1, views=500), post(2, views=0), post(3, views=None)]
    m = analytics.page_metrics(posts, 1000)
    assert m['er_view'] == pytest.approx(10.0)


# --- лучшие посты и время ---

def test_top_posts_order():
    posts = [post(1, likes=10), post(2, likes=90), post(3, likes=50)]
    top = analytics.top_posts(posts, 1000, 2)
    assert [p['post_id'] for p in top] == [2, 3]
    assert len(analytics.top_posts(posts, 1000, 5)) == 3


def test_best_time_highest_average():
    # пн 10:00 два поста (ER 2 и 4), вт 18:00 два поста (ER 5 и 5),
    # ср 12:00 один пост с ER 9, ему не верим
    mon, tue = datetime(2026, 10, 5, 10), datetime(2026, 10, 6, 18)
    wed = datetime(2026, 10, 7, 12)
    posts = [post(1, published=mon, likes=20, comments=0, reposts=0),
             post(2, published=mon, likes=40, comments=0, reposts=0),
             post(3, published=tue, likes=50, comments=0, reposts=0),
             post(4, published=tue, likes=50, comments=0, reposts=0),
             post(5, published=wed, likes=90, comments=0, reposts=0)]
    day, hour, avg, count = analytics.best_time(posts, 1000)
    assert (day, hour, count) == (1, 18, 2)
    assert avg == pytest.approx(5.0)


def test_best_time_none_when_one_post_per_slot():
    posts = [post(1, published=datetime(2026, 10, 5, 10)),
             post(2, published=datetime(2026, 10, 5, 11))]
    assert analytics.best_time(posts, 1000) is None


# --- подписчики ---

def test_follower_change_unsorted():
    snaps = [{'date': '2026-10-09', 'count': 5050},
             {'date': '2026-10-01', 'count': 5000},
             {'date': '2026-10-05', 'count': 5080}]
    assert analytics.follower_change(snaps) == (5000, 5050, 80, -30)


def test_follower_change_no_snapshots():
    assert analytics.follower_change([]) is None


# --- программа целиком ---

def run_main(monkeypatch, capsys, tmp_path, posts, snapshots):
    (tmp_path / 'posts.json').write_text(json.dumps(posts), 'utf-8')
    (tmp_path / 'followers.json').write_text(json.dumps(snapshots), 'utf-8')
    monkeypatch.setattr(analytics, 'DATA_DIR', tmp_path)
    analytics.main()
    return capsys.readouterr().out


def test_main_matches_reference(capsys):
    # на тестовых данных вывод должен совпасть с эталоном из этапа 3
    analytics.main()
    assert capsys.readouterr().out == EXPECTED.read_text('utf-8')


def test_main_page_without_snapshots(monkeypatch, capsys, tmp_path):
    # новую страницу добавили, а снимков подписчиков по ней еще нет
    posts = [vk_raw(1), vk_raw(2), tg_raw(1)]
    snaps = [{'page': 'cafe_vk', 'date': '2026-10-01', 'count': 1000}]
    out = run_main(monkeypatch, capsys, tmp_path, posts, snaps)
    assert 'Страница cafe_vk: подписчики 1000 -> 1000' in out
    assert ('Страница rival_tg: нет снимков подписчиков, '
            'показатели не считаются') in out


def test_main_zero_followers(monkeypatch, capsys, tmp_path):
    snaps = [{'page': 'rival_tg', 'date': '2026-10-01', 'count': 0}]
    out = run_main(monkeypatch, capsys, tmp_path, [tg_raw(1)], snaps)
    assert 'Страница rival_tg: подписчиков 0, показатели не считаются' in out
