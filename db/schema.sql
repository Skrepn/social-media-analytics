-- Физическая модель данных сервиса аналитики аккаунтов и сообществ.
-- СУБД PostgreSQL 18, база social_analytics.

CREATE TABLE tariff (
    tariff_id     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          varchar(50)    NOT NULL UNIQUE,
    page_limit    integer        NOT NULL CHECK (page_limit > 0),
    history_days  integer        NOT NULL CHECK (history_days > 0),
    monthly_price numeric(10, 2) NOT NULL CHECK (monthly_price >= 0)
);

CREATE TABLE client (
    client_id  integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tariff_id  integer      NOT NULL REFERENCES tariff ON DELETE RESTRICT,
    name       varchar(200) NOT NULL,
    email      varchar(254) NOT NULL UNIQUE,
    paid_until date
);

CREATE TABLE platform (
    platform_id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        varchar(20) NOT NULL UNIQUE,  -- как площадка названа в выгрузке
    name        varchar(50) NOT NULL
);

CREATE TABLE page (
    page_id     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    platform_id integer      NOT NULL REFERENCES platform ON DELETE RESTRICT,
    external_id varchar(100) NOT NULL,        -- номер или адрес в соцсети
    url         varchar(500),
    title       varchar(200),
    UNIQUE (platform_id, external_id)
);

CREATE TABLE access_key (
    key_id      integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id   integer NOT NULL REFERENCES client ON DELETE CASCADE,
    page_id     integer NOT NULL REFERENCES page ON DELETE CASCADE,
    token       text    NOT NULL,
    valid_until timestamptz
);

CREATE TABLE project (
    project_id      integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id       integer      NOT NULL REFERENCES client ON DELETE CASCADE,
    name            varchar(200) NOT NULL,
    period_start    date         NOT NULL,
    period_end      date         NOT NULL,
    report_schedule varchar(50),
    CHECK (period_end >= period_start)
);

CREATE TABLE project_page (
    project_id integer     NOT NULL REFERENCES project ON DELETE CASCADE,
    page_id    integer     NOT NULL REFERENCES page ON DELETE RESTRICT,
    role       varchar(10) NOT NULL CHECK (role IN ('own', 'competitor')),
    PRIMARY KEY (project_id, page_id)
);

CREATE TABLE post (
    post_id      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    page_id      integer     NOT NULL REFERENCES page ON DELETE CASCADE,
    external_id  bigint      NOT NULL,
    published_at timestamptz NOT NULL,
    post_type    varchar(20) NOT NULL DEFAULT 'post',
    likes        integer     NOT NULL DEFAULT 0 CHECK (likes >= 0),
    comments     integer     NOT NULL DEFAULT 0 CHECK (comments >= 0),
    reposts      integer     NOT NULL DEFAULT 0 CHECK (reposts >= 0),
    views        integer     CHECK (views >= 0),     -- null, если неизвестно
    reach        integer     CHECK (reach >= 0),     -- null, если неизвестно
    UNIQUE (page_id, external_id)                    -- повтор не попадет в базу
);

CREATE TABLE follower_snapshot (
    page_id        integer NOT NULL REFERENCES page ON DELETE CASCADE,
    snapshot_date  date    NOT NULL,
    follower_count integer NOT NULL CHECK (follower_count >= 0),
    PRIMARY KEY (page_id, snapshot_date)
);

CREATE TABLE report (
    report_id  integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id integer      NOT NULL REFERENCES project ON DELETE CASCADE,
    created_at timestamptz  NOT NULL DEFAULT now(),
    format     varchar(10)  NOT NULL
               CHECK (format IN ('xlsx', 'pdf', 'csv', 'pptx')),
    file_path  varchar(500) NOT NULL
);

-- отчет всегда берет посты одной страницы за период
CREATE INDEX post_page_published_idx ON post (page_id, published_at);
-- по внешним ключам ищут и удаляют, сами они индекс не создают
CREATE INDEX client_tariff_idx ON client (tariff_id);
CREATE INDEX access_key_client_idx ON access_key (client_id);
CREATE INDEX access_key_page_idx ON access_key (page_id);
CREATE INDEX project_client_idx ON project (client_id);
CREATE INDEX project_page_page_idx ON project_page (page_id);
CREATE INDEX report_project_idx ON report (project_id);

COMMENT ON TABLE tariff IS 'Тариф';
COMMENT ON TABLE client IS 'Клиент';
COMMENT ON TABLE platform IS 'Площадка';
COMMENT ON TABLE page IS 'Страница';
COMMENT ON TABLE access_key IS 'Ключ доступа';
COMMENT ON TABLE project IS 'Проект';
COMMENT ON TABLE project_page IS 'Страница проекта';
COMMENT ON TABLE post IS 'Публикация';
COMMENT ON TABLE follower_snapshot IS 'Снимок подписчиков';
COMMENT ON TABLE report IS 'Отчет';

-- показатели страницы, считаются так же, как в программе:
-- знаменатель ER это подписчики на конец периода (последний снимок)
CREATE VIEW page_metrics AS
WITH last_snapshot AS (
    SELECT DISTINCT ON (page_id) page_id, follower_count
    FROM follower_snapshot
    ORDER BY page_id, snapshot_date DESC
)
SELECT pg.external_id AS page,
       ls.follower_count AS followers,
       count(*) AS posts,
       round(avg(p.likes + p.comments + p.reposts) * 100.0
             / ls.follower_count, 2) AS er,
       round(avg((p.likes + p.comments + p.reposts) * 100.0
                 / nullif(p.views, 0)), 2) AS er_view,
       round(avg((p.likes + p.comments + p.reposts) * 100.0
                 / nullif(p.reach, 0)), 2) AS err,
       round(avg(p.likes) * 100.0 / ls.follower_count, 2) AS lr,
       round(avg(p.comments) * 100.0 / ls.follower_count, 3) AS tr
FROM post p
JOIN page pg USING (page_id)
JOIN last_snapshot ls USING (page_id)
WHERE ls.follower_count > 0
GROUP BY pg.page_id, pg.external_id, ls.follower_count
ORDER BY pg.page_id;
