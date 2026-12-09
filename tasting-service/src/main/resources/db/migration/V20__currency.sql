-- each user picks the currency prices are shown in, swedish kronor from the start
ALTER TABLE app_user
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'SEK'
        CHECK (currency IN ('SEK', 'EUR', 'USD', 'NOK', 'DKK', 'GBP'));

-- how much one euro is worth in each currency, updated every morning from the european central bank
CREATE TABLE exchange_rate (
                               currency   VARCHAR(3)    PRIMARY KEY,
                               per_eur    NUMERIC(12, 6) NOT NULL CHECK (per_eur > 0),
                               updated_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- starting rates so the app works before the first fetch, they get replaced when the app starts
INSERT INTO exchange_rate (currency, per_eur) VALUES
                                                  ('EUR', 1),
                                                  ('SEK', 11.0),
                                                  ('USD', 1.15),
                                                  ('NOK', 11.7),
                                                  ('DKK', 7.46),
                                                  ('GBP', 0.86);