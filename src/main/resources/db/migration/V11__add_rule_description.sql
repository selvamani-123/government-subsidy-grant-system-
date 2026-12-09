-- A plain-English description of each rule, shown to officers and the admin
ALTER TABLE scheme_criterion ADD COLUMN description VARCHAR(300);

-- Existing rules (entered by SQL earlier) use their name as the description
UPDATE scheme_criterion SET description = name WHERE description IS NULL;