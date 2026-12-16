-- a dish the user types in is saved as a kind without a dish, so it never shows among the buttons
ALTER TABLE food_kind ALTER COLUMN dish_id DROP NOT NULL;

-- each typed dish is saved once, no matter how it is written with big or small letters
CREATE UNIQUE INDEX food_kind_asked_name_idx ON food_kind (lower(name)) WHERE dish_id IS NULL;