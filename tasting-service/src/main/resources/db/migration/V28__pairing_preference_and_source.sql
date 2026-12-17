-- our suggestion is the curated mix, WHITE and RED are three wines of one colour found by the ai when asked
ALTER TABLE food_pairing
    ADD COLUMN preference VARCHAR(10) NOT NULL DEFAULT 'SUGGESTED' CHECK (preference IN ('SUGGESTED', 'WHITE', 'RED'));

-- the review or article an ai suggestion came from, empty for our own curated wines
ALTER TABLE food_pairing ADD COLUMN source_url VARCHAR(500);

-- a kind now has three wines per preference
ALTER TABLE food_pairing DROP CONSTRAINT food_pairing_kind_id_rank_key;
ALTER TABLE food_pairing ADD CONSTRAINT food_pairing_kind_preference_rank_key UNIQUE (kind_id, preference, rank);