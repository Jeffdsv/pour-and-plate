-- three real bottles for a suggested wine, found by the ai sommelier and saved so the next click is free
-- each bottle keeps the link to the review it came from, so anyone can check it
CREATE TABLE food_bottle (
                             id         BIGSERIAL    PRIMARY KEY,
                             pairing_id BIGINT       NOT NULL REFERENCES food_pairing (id) ON DELETE CASCADE,
    -- GEMS are small estates and hidden regions, CLASSICS are famous names at a fair price
                             mode       VARCHAR(10)  NOT NULL CHECK (mode IN ('GEMS', 'CLASSICS')),
                             rank       SMALLINT     NOT NULL CHECK (rank BETWEEN 1 AND 3),
                             producer   VARCHAR(120) NOT NULL,
                             wine       VARCHAR(160) NOT NULL,
                             country    VARCHAR(80),
                             region     VARCHAR(120),
    -- empty when no reliable price was found
                             price_eur  NUMERIC(6, 2) CHECK (price_eur IS NULL OR price_eur > 0),
                             why        VARCHAR(300) NOT NULL,
                             source_url VARCHAR(500) NOT NULL,
    -- AI until approved in the admin view, then CURATED
                             source     VARCHAR(10)  NOT NULL DEFAULT 'AI' CHECK (source IN ('CURATED', 'AI')),
                             created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                             UNIQUE (pairing_id, mode, rank)
);