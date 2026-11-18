-- =================================================================
-- V1 : Core tables + F6 Scholarship Management
-- PassageAI – CSE470
-- =================================================================

-- 1. Identity -------------------------------------------------------
CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'APPLICANT',
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role  CHECK (role IN ('APPLICANT','ADMIN'))
);

-- 2. Geographic reference -------------------------------------------
CREATE TABLE countries (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    country_code CHAR(2)      NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL
);

-- 3. Scholarships (F6) ---------------------------------------------
CREATE TABLE scholarships (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    country_id                 UUID         NOT NULL REFERENCES countries(id),
    name                       VARCHAR(500) NOT NULL,
    provider                   VARCHAR(500),
    academic_level             VARCHAR(50),
    field_of_study             VARCHAR(255),
    funding_type               VARCHAR(50),
    amount                     NUMERIC(14,2),
    currency_code              CHAR(3),
    deadline                   DATE,
    eligibility_text           TEXT,
    official_url               VARCHAR(2048),
    all_nationalities_eligible BOOLEAN NOT NULL DEFAULT FALSE,
    publication_status         VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sch_level CHECK (
        academic_level IS NULL
        OR academic_level IN ('HIGH_SCHOOL','BACHELOR','MASTER','PHD','POSTDOC','ANY')
    ),
    CONSTRAINT ck_sch_funding CHECK (
        funding_type IS NULL
        OR funding_type IN ('FULL','PARTIAL','TUITION_ONLY','STIPEND','GRANT','OTHER')
    ),
    CONSTRAINT ck_sch_pub CHECK (
        publication_status IN ('DRAFT','APPROVED','WITHDRAWN')
    )
);

CREATE INDEX idx_scholarships_country  ON scholarships(country_id);
CREATE INDEX idx_scholarships_level    ON scholarships(academic_level);
CREATE INDEX idx_scholarships_deadline ON scholarships(deadline);
CREATE INDEX idx_scholarships_status   ON scholarships(publication_status);

-- User saved scholarships
CREATE TABLE saved_scholarships (
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    scholarship_id UUID NOT NULL REFERENCES scholarships(id) ON DELETE CASCADE,
    saved_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, scholarship_id)
);

-- =================================================================
-- 4. Seed countries
-- =================================================================
INSERT INTO countries (country_code, name) VALUES
  ('US','United States'),('GB','United Kingdom'),('CA','Canada'),
  ('AU','Australia'),('DE','Germany'),('FR','France'),('NL','Netherlands'),
  ('SE','Sweden'),('JP','Japan'),('KR','South Korea'),('MY','Malaysia'),
  ('SG','Singapore'),('BD','Bangladesh'),('IN','India'),('NZ','New Zealand'),
  ('IE','Ireland'),('FI','Finland'),('NO','Norway'),('DK','Denmark'),
  ('IT','Italy'),('ES','Spain'),('CH','Switzerland'),('AT','Austria'),
  ('HU','Hungary'),('CZ','Czech Republic'),('PL','Poland'),('TR','Turkey'),
  ('CN','China'),('HK','Hong Kong'),('TW','Taiwan');

-- =================================================================
-- 5. Seed dev admin user (password: admin123  — BCrypt hash)
-- =================================================================
INSERT INTO users (email, password_hash, full_name, role) VALUES
  ('admin@passageai.dev',
   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lbe',
   'PassageAI Admin', 'ADMIN');

-- =================================================================
-- 6. Seed sample scholarships
-- =================================================================
INSERT INTO scholarships
    (country_id, name, provider, academic_level, funding_type,
     amount, currency_code, deadline, eligibility_text, official_url,
     all_nationalities_eligible, publication_status)
SELECT c.id, v.name, v.provider, v.level, v.funding,
       v.amount, v.currency, v.deadline::DATE, v.eligibility, v.url,
       v.all_nat, 'APPROVED'
FROM (VALUES
  ('US','Fulbright Foreign Student Program','U.S. Department of State','MASTER','FULL',
   NULL,'USD','2027-02-01',
   'Open to international students from 155+ countries. Requires bachelor''s degree and English proficiency.',
   'https://foreign.fulbrightonline.org/',TRUE),

  ('GB','Chevening Scholarships','UK Government','MASTER','FULL',
   NULL,'GBP','2027-11-07',
   'For outstanding emerging leaders. Requires 2+ years work experience and return to home country afterward.',
   'https://www.chevening.org/',TRUE),

  ('AU','Australia Awards Scholarships','Australian Government','MASTER','FULL',
   NULL,'AUD','2027-05-01',
   'Available to citizens of participating Indo-Pacific countries. Covers tuition, travel, and living expenses.',
   'https://www.dfat.gov.au/people-to-people/australia-awards',TRUE),

  ('DE','DAAD Scholarships','DAAD','MASTER','PARTIAL',
   861.00,'EUR','2027-10-15',
   'Monthly stipend for international students in Germany. Many programs across different fields available.',
   'https://www.daad.de/en/',TRUE),

  ('CA','Vanier Canada Graduate Scholarships','Government of Canada','PHD','FULL',
   50000.00,'CAD','2027-11-01',
   'For doctoral students demonstrating leadership and research excellence. Must be nominated by a Canadian institution.',
   'https://vanier.gc.ca/',TRUE),

  ('JP','MEXT Scholarship','Japanese Government','BACHELOR','FULL',
   117000.00,'JPY','2027-04-15',
   'Full scholarship including tuition, monthly allowance, and round-trip airfare for international students.',
   'https://www.studyinjapan.go.jp/en/',TRUE),

  ('NL','Holland Scholarship','Dutch Ministry of Education','BACHELOR','PARTIAL',
   5000.00,'EUR','2027-05-01',
   'One-time €5,000 for non-EU/EEA students starting bachelor or master programs at Dutch universities.',
   'https://www.studyinholland.nl/finances/scholarships/holland-scholarship',TRUE),

  ('SE','Swedish Institute Scholarships','Swedish Institute','MASTER','FULL',
   NULL,'SEK','2027-02-10',
   'Covers tuition, living costs, and travel grant for students from eligible countries pursuing master programs.',
   'https://si.se/en/apply/scholarships/',FALSE),

  ('KR','Korean Government Scholarship (KGSP)','Korean Government','BACHELOR','FULL',
   NULL,'KRW','2027-03-15',
   'Full scholarship including Korean language training, tuition, monthly allowance, medical insurance, and airfare.',
   'https://www.studyinkorea.go.kr/',TRUE),

  ('MY','Malaysian International Scholarship','Malaysian Government','MASTER','FULL',
   NULL,'MYR','2027-07-31',
   'For international students pursuing postgraduate studies at top Malaysian universities. Academic excellence required.',
   'https://biasiswa.mohe.gov.my/',TRUE),

  ('FR','Eiffel Excellence Scholarship','French Ministry of Foreign Affairs','MASTER','FULL',
   1181.00,'EUR','2027-01-10',
   'Monthly allowance for master and PhD students. French institutions must nominate candidates.',
   'https://www.campusfrance.org/en/eiffel-scholarship-program-of-excellence',TRUE),

  ('US','Hubert H. Humphrey Fellowship','U.S. Department of State','MASTER','FULL',
   NULL,'USD','2027-06-01',
   'Non-degree program for mid-career professionals. Covers tuition, living allowance, travel, and insurance.',
   'https://www.humphreyfellowship.org/',TRUE),

  ('GB','Commonwealth Scholarships','Commonwealth Scholarship Commission','MASTER','FULL',
   NULL,'GBP','2027-12-18',
   'For students from low and middle income Commonwealth countries. Covers tuition, airfare, and stipend.',
   'https://cscuk.fcdo.gov.uk/scholarships/',FALSE),

  ('NZ','New Zealand Scholarships','NZ Ministry of Foreign Affairs','BACHELOR','FULL',
   NULL,'NZD','2027-03-28',
   'Available for students from selected Pacific, Asian, and African countries to study at NZ universities.',
   'https://www.nzscholarships.govt.nz/',FALSE),

  ('CH','Swiss Government Excellence Scholarships','Swiss Confederation','PHD','FULL',
   1920.00,'CHF','2027-12-01',
   'Monthly stipend for PhD and postdoctoral researchers. Apply through Swiss embassy in home country.',
   'https://www.sbfi.admin.ch/sbfi/en/home/education/scholarships-and-grants/swiss-government-excellence-scholarships.html',TRUE),

  ('FI','Finland Scholarships','Universities Finland UNIFI','MASTER','PARTIAL',
   NULL,'EUR','2027-01-31',
   'Partial scholarships offered by Finnish universities to talented non-EU/EEA international students.',
   'https://www.studyinfinland.fi/scholarships',TRUE),

  ('NO','Quota Scheme Norway','Norwegian Government','MASTER','FULL',
   NULL,'NOK','2027-03-01',
   'Scholarships for students from developing countries, Central and Eastern Europe, and Central Asia.',
   'https://www.siu.no/en/scholarship-programme',FALSE),

  ('IE','Government of Ireland International Education Scholarships','Irish Government','MASTER','FULL',
   10000.00,'EUR','2027-02-15',
   'Up to €10,000 for outstanding international students pursuing postgraduate studies in Ireland.',
   'https://hea.ie/funding-governance-performance/funding/international-funding/government-of-ireland-international-education-scholarship/',TRUE),

  ('SG','ASEAN Scholarships','Singapore Ministry of Education','BACHELOR','FULL',
   NULL,'SGD','2027-03-31',
   'Full scholarships for ASEAN nationals for undergraduate studies in Singapore. Covers tuition and living allowance.',
   'https://www.moe.gov.sg/financial-matters/awards-scholarships/asean-scholarships',FALSE),

  ('IN','ICCR Scholarships','Indian Council for Cultural Relations','BACHELOR','FULL',
   NULL,'INR','2027-02-28',
   'For foreign nationals to pursue undergraduate or postgraduate studies at Indian universities across various disciplines.',
   'https://a2ascholarships.iccr.gov.in/',TRUE)
) AS v(cc, name, provider, level, funding, amount, currency, deadline, eligibility, url, all_nat)
JOIN countries c ON c.country_code = v.cc;
