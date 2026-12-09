-- each producer gets its own colours, so a white search no longer shows producers known only for red
ALTER TABLE wine_producer ADD COLUMN colours TEXT[];

-- most producers make the same colours as their region
UPDATE wine_producer p
SET colours = r.colours
    FROM wine_region r
WHERE r.id = p.region_id;

-- producers known for only some of the colours in their region, from their notes
UPDATE wine_producer p
SET colours = v.colours
    FROM (VALUES
    ('Swartland', 'Mullineux', ARRAY['RED']),
    ('Swartland', 'Porseleinberg', ARRAY['RED']),
    ('Swartland', 'Klein Amoskuil', ARRAY['RED']),
    ('Swartland', 'Vinevenom', ARRAY['RED']),
    ('Swartland', 'Kloovenburg', ARRAY['RED']),
    ('Elim and Agulhas', 'Strandveld', ARRAY['RED']),
    ('Canary Islands', 'Suertes del Marqués', ARRAY['RED']),
    ('Penedès', 'Cisteller', ARRAY['WHITE']),
    ('Etna', 'Terre Nere', ARRAY['RED']),
    ('Etna', 'Passopisciaro', ARRAY['RED']),
    ('Jura', 'Domaine de la Borde', ARRAY['RED']),
    ('Jura', 'Domaine de Saint-Pierre', ARRAY['RED', 'WHITE']),
    ('Troodos Mountains', 'Kyperounda', ARRAY['WHITE']),
    ('Troodos Mountains', 'Zambartas', ARRAY['RED']),
    ('Banat', 'Cramele Recaș', ARRAY['RED'])
) AS v (region, name, colours)
JOIN wine_region r ON r.name = v.region
WHERE p.region_id = r.id AND p.name = v.name;

-- from now on every producer must have at least one known colour
ALTER TABLE wine_producer
    ALTER COLUMN colours SET NOT NULL,
    ADD CONSTRAINT wine_producer_colours_check
        CHECK (colours <@ ARRAY['RED', 'WHITE', 'ROSE', 'SPARKLING', 'ORANGE'] AND cardinality(colours) > 0);