-- Справочники и демонстрационный проект: тариф, клиент и две страницы,
-- своя во ВКонтакте и канал конкурента в Телеграме.

INSERT INTO platform (code, name) VALUES
    ('vk', 'ВКонтакте'),
    ('telegram', 'Телеграм');

INSERT INTO tariff (name, page_limit, history_days, monthly_price) VALUES
    ('Базовый', 5, 90, 990.00),
    ('Агентство', 50, 365, 4990.00);

INSERT INTO client (tariff_id, name, email, paid_until)
SELECT tariff_id, 'Кофейня у дома', 'cafe@example.com', DATE '2026-12-31'
FROM tariff WHERE name = 'Базовый';

INSERT INTO page (platform_id, external_id, title)
SELECT platform_id, 'cafe_vk', 'Кофейня у дома'
FROM platform WHERE code = 'vk';

INSERT INTO page (platform_id, external_id, title)
SELECT platform_id, 'rival_tg', 'Канал конкурента'
FROM platform WHERE code = 'telegram';

INSERT INTO project (client_id, name, period_start, period_end,
                     report_schedule)
SELECT client_id, 'Октябрь 2026', DATE '2026-10-01', DATE '2026-10-31',
       'каждый понедельник'
FROM client WHERE email = 'cafe@example.com';

INSERT INTO project_page (project_id, page_id, role)
SELECT pr.project_id, pg.page_id,
       CASE pg.external_id WHEN 'cafe_vk' THEN 'own' ELSE 'competitor' END
FROM project pr CROSS JOIN page pg
WHERE pr.name = 'Октябрь 2026';
