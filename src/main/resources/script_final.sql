BEGIN;

-- Habilitar la extensión para generar UUIDs y encriptar contraseñas
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ==========================================
-- 1. ROLES
-- ==========================================
INSERT INTO
    roles (id_role, name)
SELECT gen_random_uuid ()::text, v.n
FROM (
        VALUES ('ADMIN'), ('VETERINARIO'), ('RECEPCIONISTA'), ('CLIENTE')
    ) AS v (n)
ON CONFLICT (name) DO NOTHING;

-- ==========================================
-- 2. USUARIOS
-- (Contraseña: Admin1234, Vet12345, Dueno123!)
-- ==========================================
INSERT INTO
    users (
        id_user,
        username,
        password,
        email,
        active,
        role_id,
        created_at,
        updated_at
    )
SELECT
    gen_random_uuid ()::text,
    v.username,
    v.pwd,
    v.email,
    true,
    (
        SELECT id_role
        FROM roles
        WHERE
            name = v.rol
    ),
    now(),
    now()
FROM (
        VALUES (
                'camila.rojas', 'camila.rojas@sanmarcos.cl', 'VETERINARIO', '$2a$10$nF6XlsjeMhY3.TL57QVh.uISmLdgiWw6FrbBuopIT8VaJvtMO9J.e'
            ), (
                'matias.fuentes', 'matias.fuentes@sanmarcos.cl', 'VETERINARIO', '$2a$10$t1lTEJEsih9YRYcKhIeiS.bskDq0K2q.x5r5uTn.0/3fu8Uao/jxm'
            ), (
                'javiera.soto', 'javiera.soto@gmail.com', 'CLIENTE', '$2a$10$3wdSFJ6JXqAA4UXANNWCNOTGOzUmJxPg2jGRsfSxLvanykq/o9C2e'
            ), (
                'cristobal.munoz', 'cristobal.munoz@gmail.com', 'CLIENTE', '$2a$10$cinMrN2nEFtltTJOU5FJfeo07/mw9kMEBbu5axe4znAZmDeOuEAB.'
            ), (
                'francisca.araya', 'francisca.araya@gmail.com', 'CLIENTE', '$2a$10$0Ga5ijHpJstfgg2WImdLeu43ADd/bEbr3J0KnUnkY1.gfjToEjjOG'
            )
    ) AS v (username, email, rol, pwd)
ON CONFLICT DO NOTHING;

-- ==========================================
-- 3. MASCOTAS
-- ==========================================
INSERT INTO
    pets (
        id_pet,
        name,
        species,
        breed,
        age,
        owner_id
    )
SELECT gen_random_uuid ()::text, v.name, v.species, v.breed, v.age, (
        SELECT id_user
        FROM users
        WHERE
            username = v.owner
    )
FROM (
        VALUES (
                'Luna', 'Perro', 'Labrador', 3, 'javiera.soto'
            ), (
                'Michi', 'Gato', 'Siamés', 2, 'javiera.soto'
            ), (
                'Rocky', 'Perro', 'Pastor Alemán', 5, 'cristobal.munoz'
            ), (
                'Canela', 'Perro', 'Poodle', 1, 'cristobal.munoz'
            ), (
                'Simba', 'Gato', 'Mestizo', 4, 'francisca.araya'
            ), (
                'Kiwi', 'Ave', 'Cacatúa', 2, 'francisca.araya'
            )
    ) AS v (
        name, species, breed, age, owner
    );

-- ==========================================
-- 4. CATEGORÍAS DE SERVICIO
-- ==========================================
INSERT INTO
    service_categories (id_service_category, name)
VALUES (
        gen_random_uuid ()::text,
        'Consultas'
    ),
    (
        gen_random_uuid ()::text,
        'Vacunación'
    ),
    (
        gen_random_uuid ()::text,
        'Cirugía'
    ),
    (
        gen_random_uuid ()::text,
        'Desparasitación'
    ),
    (
        gen_random_uuid ()::text,
        'Exámenes'
    ),
    (
        gen_random_uuid ()::text,
        'Otros'
    )
ON CONFLICT (name) DO NOTHING;

-- ==========================================
-- 5. SERVICIOS (Del Excel con DESTACADOS)
-- ==========================================
INSERT INTO
    services (
        id_service,
        name,
        description,
        price,
        category_id,
        available,
        featured
    )
VALUES
    -- Consultas (Destacados: Consulta general, Consulta urgencia)
    (
        gen_random_uuid ()::text,
        'Consulta general',
        'Perro / Gato - 30 min',
        15000,
        (
            SELECT id_service_category
            FROM service_categories
            WHERE
                name = 'Consultas'
        ),
        true,
        true
    ),
    (
        gen_random_uuid ()::text,
        'Consulta urgencia',
        'Perro / Gato - 30 min - Fuera de horario +$10.000',
        25000,
        (
            SELECT id_service_category
            FROM service_categories
            WHERE
                name = 'Consultas'
        ),
        true,
        true
    ),
    (
        gen_random_uuid ()::text,
        'Control postoperatorio',
        'Perro / Gato - 20 min',
        10000,
        (
            SELECT id_service_category
            FROM service_categories
            WHERE
                name = 'Consultas'
        ),
        true,
        false
    ),
    (
        gen_random_uuid ()::text,
        'Consulta ave / conejo',
        'Ave / Conejo - 30 min',
        18000,
        (
            SELECT id_service_category
            FROM service_categories
            WHERE
                name = 'Consultas'
        ),
        true,
        false
    ),
    (
        gen_random_uuid ()::text,
        'Segunda opinión médica',
        'Todas - 40 min - Requiere ficha previa',
        20000,
        (
            SELECT id_service_category
            FROM service_categories
            WHERE
                name = 'Consultas'
        ),
        true,
        false
    ),

-- Vacunación (Destacados: Antirrábica canina y triple felina)
(
    gen_random_uuid ()::text,
    'Vacuna antirrábica canina',
    'Perro - 10 min - Obligatoria por ley',
    12000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Vacuna sextuple canina',
    'Perro - 10 min - Refuerzo anual',
    18000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Vacuna bivalente felina',
    'Gato - 10 min - Refuerzo anual',
    15000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Vacuna triple felina',
    'Gato - 10 min - Refuerzo anual',
    17000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Vacuna Bordetella canina',
    'Perro - 10 min - Tos de las perreras',
    14000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Vacuna antirrábica felina',
    'Gato - 10 min',
    12000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Vacunación'
    ),
    true,
    false
),

-- Cirugía (Destacados: Esterilización canina)
(
    gen_random_uuid ()::text,
    'Esterilización hembra canina',
    'Perra - 90 min - Incluye anestesia y hospitalización 24h',
    80000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Esterilización macho canino',
    'Perro - 60 min - Incluye anestesia',
    60000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Esterilización hembra felina',
    'Gata - 60 min - Incluye anestesia y hospitalización 12h',
    65000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Esterilización macho felino',
    'Gato - 45 min - Incluye anestesia',
    50000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Extirpación de tumor cutáneo',
    'Perro / Gato - 60 min - Precio referencial',
    120000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Cesárea de urgencia',
    'Perra / Gata - 120 min',
    180000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Cirugía'
    ),
    true,
    false
),

-- Desparasitación
(
    gen_random_uuid ()::text,
    'Desparasitación interna pequeños (<10 kg)',
    'Perro - 5 min',
    8000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Desparasitación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Desparasitación interna medianos (10-25 kg)',
    'Perro - 5 min',
    9500,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Desparasitación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Desparasitación interna grandes (>25 kg)',
    'Perro - 5 min',
    11000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Desparasitación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Desparasitación interna felina',
    'Gato - 5 min',
    8000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Desparasitación'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Antiparasitario externo (pipeta)',
    'Perro / Gato - 5 min - Incluye aplicación',
    7500,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Desparasitación'
    ),
    true,
    false
),

-- Exámenes (Destacados: Hemograma y Ecografía)
(
    gen_random_uuid ()::text,
    'Hemograma completo',
    'Perro / Gato - 30 min - Resultado en 24-48 h',
    22000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Exámenes'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Perfil bioquímico completo',
    'Perro / Gato - 30 min - Resultado en 24-48 h',
    35000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Exámenes'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Radiografía (1 proyección)',
    'Perro / Gato - 20 min',
    28000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Exámenes'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Ecografía abdominal',
    'Perro / Gato - 30 min',
    45000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Exámenes'
    ),
    true,
    true
),
(
    gen_random_uuid ()::text,
    'Test de leishmaniasis',
    'Perro - 20 min',
    18000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Exámenes'
    ),
    true,
    false
),

-- Otros
(
    gen_random_uuid ()::text,
    'Corte de uñas',
    'Perro / Gato - 15 min',
    5000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Otros'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Limpieza dental',
    'Perro / Gato - 45 min - Requiere anestesia',
    55000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Otros'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Microchip identificación',
    'Perro / Gato - 10 min - Incluye registro',
    15000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Otros'
    ),
    true,
    false
),
(
    gen_random_uuid ()::text,
    'Hospitalización (por día)',
    'Perro / Gato - 24 h - Incluye monitoreo',
    30000,
    (
        SELECT id_service_category
        FROM service_categories
        WHERE
            name = 'Otros'
    ),
    true,
    false
);

-- ==========================================
-- 6. CATEGORÍAS DE MEDICAMENTOS
-- ==========================================
INSERT INTO
    medicine_categories (id_medicine_category, name)
VALUES (
        gen_random_uuid ()::text,
        'Antibióticos'
    ),
    (
        gen_random_uuid ()::text,
        'Antiparasitarios'
    ),
    (
        gen_random_uuid ()::text,
        'Antiinflamatorios'
    ),
    (
        gen_random_uuid ()::text,
        'Dermatología'
    ),
    (
        gen_random_uuid ()::text,
        'Digestivo'
    ),
    (
        gen_random_uuid ()::text,
        'Cardíaco'
    ),
    (
        gen_random_uuid ()::text,
        'Analgésicos'
    ),
    (
        gen_random_uuid ()::text,
        'Vacunas'
    ),
    (
        gen_random_uuid ()::text,
        'Suplementos'
    )
ON CONFLICT (name) DO NOTHING;

-- ==========================================
-- 7. MEDICAMENTOS (Del Excel)
-- ==========================================
INSERT INTO
    medicines (
        id_medicine,
        name,
        description,
        price,
        stock,
        active,
        category_id
    )
VALUES (
        gen_random_uuid ()::text,
        'Amoxibay 250mg',
        'Amoxicilina - Blíster 10 comp.',
        4200,
        45,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antibióticos'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Enrox 50mg',
        'Enrofloxacino - Blíster 10 comp.',
        6800,
        30,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antibióticos'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Metrobay 250mg',
        'Metronidazol - Blíster 10 comp.',
        3900,
        28,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antibióticos'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Nexgard',
        'Afoxolaner - Masticable 1 unid.',
        9500,
        60,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiparasitarios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Bravecto',
        'Fluralaner - Masticable 1 unid.',
        18900,
        40,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiparasitarios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Revolution Plus',
        'Selamectina+Sarolaner - Pipeta 1 unid.',
        14500,
        35,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiparasitarios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Drontal Plus',
        'Praziquantel+Pamoato - Comprimido 1 unid.',
        3200,
        80,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiparasitarios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Milbemax Gato',
        'Milbemicina+Praziq. - Comprimido 2 unid.',
        6800,
        50,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiparasitarios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Meloxicam 1mg',
        'Meloxicam - Blíster 10 comp.',
        4500,
        55,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiinflamatorios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Carprofen 50mg',
        'Carprofeno - Blíster 10 comp.',
        9800,
        30,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Antiinflamatorios'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Clorhexidina shampoo',
        'Clorhexidina 2% - Frasco 250ml',
        8900,
        25,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Dermatología'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Malaseb shampoo',
        'Miconazol+Clorhex. - Frasco 250ml',
        12500,
        20,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Dermatología'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Apoquel 16mg',
        'Oclacitinib - Blíster 10 comp.',
        22000,
        18,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Dermatología'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Probifor',
        'Bacillus clausii - Sobre 5ml x10',
        5600,
        40,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Digestivo'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Omeprazol 10mg vet',
        'Omeprazol - Blíster 10 comp.',
        3800,
        35,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Digestivo'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Vetmedin 2.5mg',
        'Pimobendan - Blíster 10 comp.',
        28000,
        15,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Cardíaco'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Tramadol 50mg vet',
        'Tramadol - Blíster 10 comp.',
        5200,
        22,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Analgésicos'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Nobivac DHPPi',
        'Vacuna polivalente - Vial 1 dosis',
        8500,
        48,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Vacunas'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Nobivac Rabies',
        'Vacuna antirrábica - Vial 1 dosis',
        5800,
        60,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Vacunas'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Felocell CVR',
        'Vacuna triple felina - Vial 1 dosis',
        7200,
        36,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Vacunas'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Omega vet 3-6-9',
        'Ácidos grasos omega - Frasco 100ml',
        9900,
        30,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Suplementos'
        )
    ),
    (
        gen_random_uuid ()::text,
        'Condrovet forte',
        'Condroitín+Glucos. - Blíster 30 comp.',
        14500,
        25,
        true,
        (
            SELECT id_medicine_category
            FROM medicine_categories
            WHERE
                name = 'Suplementos'
        )
    );

-- ==========================================
-- 8. ESTADOS DE CITA
-- ==========================================
INSERT INTO
    appointment_statuses (id_appointment_status, name)
VALUES (
        gen_random_uuid ()::text,
        'PENDIENTE'
    ),
    (
        gen_random_uuid ()::text,
        'CONFIRMADA'
    ),
    (
        gen_random_uuid ()::text,
        'COMPLETADA'
    ),
    (
        gen_random_uuid ()::text,
        'CANCELADA'
    )
ON CONFLICT (name) DO NOTHING;

-- ==========================================
-- 9. CITAS DE PRUEBA
-- ==========================================
INSERT INTO
    appointments (
        id_appointment,
        pet_id,
        user_id,
        service_id,
        scheduled_at,
        status_id
    )
SELECT
    gen_random_uuid ()::text,
    p.id_pet,
    p.owner_id,
    s.id_service,
    now() + interval '1 day',
    st.id_appointment_status
FROM
    pets p
    JOIN services s ON s.name = 'Consulta general'
    JOIN appointment_statuses st ON st.name = 'CONFIRMADA'
WHERE
    p.name = 'Luna';

COMMIT;

