"""Загружает тестовые публикации и снимки подписчиков в базу PostgreSQL.

Подключение берется из переменных окружения PGHOST, PGPORT, PGDATABASE,
PGUSER и PGPASSWORD, в коде паролей нет.
"""
import json
import sys
from datetime import timedelta, timezone
from pathlib import Path

import psycopg

ROOT = Path(__file__).resolve().parent.parent
DATA_DIR = ROOT / 'social_analytics' / 'data'
MSK = timezone(timedelta(hours=3))

# записи приводим к одному виду той же функцией, что и в программе
sys.path.insert(0, str(ROOT / 'social_analytics'))
from analytics import normalize_post  # pylint: disable=wrong-import-position

PAGE_SQL = """
    INSERT INTO page (platform_id, external_id)
    SELECT platform_id, %s FROM platform WHERE code = %s
    ON CONFLICT (platform_id, external_id) DO NOTHING
"""
FIND_PAGE_SQL = """
    SELECT page_id FROM page JOIN platform USING (platform_id)
    WHERE platform.code = %s AND page.external_id = %s
"""
POST_SQL = """
    INSERT INTO post (page_id, external_id, published_at, likes, comments,
                      reposts, views, reach)
    VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
    ON CONFLICT (page_id, external_id) DO NOTHING
"""
SNAPSHOT_SQL = """
    INSERT INTO follower_snapshot (page_id, snapshot_date, follower_count)
    VALUES (%s, %s, %s)
    ON CONFLICT (page_id, snapshot_date)
    DO UPDATE SET follower_count = EXCLUDED.follower_count
"""


def page_ids(cur, raw_posts: list) -> dict:
    """Находит или добавляет страницы, возвращает их коды в базе."""
    ids = {}
    for raw in raw_posts:
        key = (raw['platform'], raw['page'])
        if raw['page'] not in ids:
            cur.execute(PAGE_SQL, (key[1], key[0]))
            cur.execute(FIND_PAGE_SQL, key)
            ids[raw['page']] = cur.fetchone()[0]
    return ids


def main() -> None:
    """Читает json-файлы и пишет записи в базу одной транзакцией."""
    raw_posts = json.loads((DATA_DIR / 'posts.json').read_text('utf-8'))
    snapshots = json.loads((DATA_DIR / 'followers.json').read_text('utf-8'))
    with psycopg.connect() as conn, conn.cursor() as cur:
        ids = page_ids(cur, raw_posts)
        added = 0
        for raw in raw_posts:
            post = normalize_post(raw)
            cur.execute(POST_SQL, (
                ids[post['page']], post['post_id'],
                post['published'].replace(tzinfo=MSK), post['likes'],
                post['comments'], post['reposts'], post['views'],
                post['reach']))
            added += cur.rowcount
        for snap in snapshots:
            cur.execute(SNAPSHOT_SQL,
                        (ids[snap['page']], snap['date'], snap['count']))
    print(f'Публикаций в файле: {len(raw_posts)}, добавлено: {added}, '
          f'пропущено повторов: {len(raw_posts) - added}')
    print(f'Снимков подписчиков: {len(snapshots)}')


if __name__ == '__main__':
    main()
