INSERT INTO transaction_categories (id, user_id, name, icon, color, is_income, is_system, sort_order)
VALUES
    -- Depenses
    (gen_random_uuid(), NULL, 'Alimentation', 'shopping-cart', '#FF6B6B', FALSE, TRUE, 1),
    (gen_random_uuid(), NULL, 'Loyer / Logement', 'home', '#4ECDC4', FALSE, TRUE, 2),
    (gen_random_uuid(), NULL, 'Transports', 'car', '#45B7D1', FALSE, TRUE, 3),
    (gen_random_uuid(), NULL, 'Loisirs', 'gamepad', '#FFA07A', FALSE, TRUE, 4),
    (gen_random_uuid(), NULL, 'Sante', 'heart', '#98D8C8', FALSE, TRUE, 5),
    (gen_random_uuid(), NULL, 'Abonnements', 'repeat', '#C39BD3', FALSE, TRUE, 6),
    (gen_random_uuid(), NULL, 'Impots et taxes', 'file-text', '#5D6D7E', FALSE, TRUE, 7),
    (gen_random_uuid(), NULL, 'Vetements', 'shopping-bag', '#F8B739', FALSE, TRUE, 8),
    (gen_random_uuid(), NULL, 'Restaurants', 'coffee', '#E67E22', FALSE, TRUE, 9),
    (gen_random_uuid(), NULL, 'Education', 'book', '#3498DB', FALSE, TRUE, 10),
    (gen_random_uuid(), NULL, 'Cadeaux', 'gift', '#E74C3C', FALSE, TRUE, 11),
    (gen_random_uuid(), NULL, 'Autres depenses', 'more-horizontal', '#BDC3C7', FALSE, TRUE, 99),

    -- Revenus
    (gen_random_uuid(), NULL, 'Salaire', 'briefcase', '#52BE80', TRUE, TRUE, 1),
    (gen_random_uuid(), NULL, 'Revenus complementaires', 'trending-up', '#76D7C4', TRUE, TRUE, 2),
    (gen_random_uuid(), NULL, 'Remboursements', 'corner-down-right', '#85C1E9', TRUE, TRUE, 3),
    (gen_random_uuid(), NULL, 'Investissements', 'pie-chart', '#48C9B0', TRUE, TRUE, 4),
    (gen_random_uuid(), NULL, 'Autres revenus', 'plus-circle', '#ABEBC6', TRUE, TRUE, 99);
