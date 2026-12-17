-- where the bottles can be bought, SE means at Systembolaget, ANY means anywhere in the world
ALTER TABLE food_bottle
    ADD COLUMN market VARCHAR(5) NOT NULL DEFAULT 'ANY' CHECK (market IN ('SE', 'ANY'));

-- the same wine can now have three bottles per mode and per market
ALTER TABLE food_bottle DROP CONSTRAINT food_bottle_pairing_id_mode_rank_key;
ALTER TABLE food_bottle ADD CONSTRAINT food_bottle_pairing_mode_market_rank_key UNIQUE (pairing_id, mode, market, rank);