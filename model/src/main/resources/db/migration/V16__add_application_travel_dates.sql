-- F19/F20 travel planning: the dates the departure and arrival checklists are
-- counted from. Both stay empty until the applicant creates the plan. The tasks
-- themselves are ordinary rows in tasks (category DEPARTURE or ARRIVAL).

ALTER TABLE applications ADD COLUMN departure_date DATE;
ALTER TABLE applications ADD COLUMN arrival_date DATE;

ALTER TABLE applications ADD CONSTRAINT chk_applications_travel_dates
    CHECK (departure_date IS NULL OR arrival_date IS NULL
           OR arrival_date >= departure_date);
