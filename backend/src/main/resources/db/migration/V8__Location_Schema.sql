
-- ============================================================================
-- LOCATIONS  (master / reference table)
-- BIGINT IDENTITY — reference data, not a domain entity.
-- Seeded in V3. Structured location data for preference selection.
-- display_name is the human-readable label shown in the UI.
-- ============================================================================

CREATE TABLE locations (
                           id           BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           city         VARCHAR(100),
                           state        VARCHAR(100),
                           country      VARCHAR(100) NOT NULL,
                           display_name VARCHAR(200) NOT NULL UNIQUE,
                           is_remote    BOOLEAN      NOT NULL DEFAULT FALSE,
                           is_active    BOOLEAN      NOT NULL DEFAULT TRUE
);


-- ============================================================================
-- INDEXES
-- ============================================================================

-- locations
CREATE INDEX idx_locations_display_name ON locations(display_name);
CREATE INDEX idx_locations_country      ON locations(country);
CREATE INDEX idx_locations_is_active    ON locations(is_active);



-- ============================================================================
-- SEED
-- ============================================================================

INSERT INTO locations (city, state, country, display_name, is_remote) VALUES
                                                                          (NULL,          NULL,             'Remote',  'Remote',              TRUE),
                                                                          ('Hyderabad',   'Telangana',      'India',   'Hyderabad, India',    FALSE),
                                                                          ('Bangalore',   'Karnataka',      'India',   'Bangalore, India',    FALSE),
                                                                          ('Mumbai',      'Maharashtra',    'India',   'Mumbai, India',       FALSE),
                                                                          ('Delhi',       'Delhi',          'India',   'Delhi, India',        FALSE),
                                                                          ('Chennai',     'Tamil Nadu',     'India',   'Chennai, India',      FALSE),
                                                                          ('Pune',        'Maharashtra',    'India',   'Pune, India',         FALSE),
                                                                          ('Kolkata',     'West Bengal',    'India',   'Kolkata, India',      FALSE),
                                                                          ('Noida',       'Uttar Pradesh',  'India',   'Noida, India',        FALSE),
                                                                          ('Gurgaon',     'Haryana',        'India',   'Gurgaon, India',      FALSE),
                                                                          ('Ahmedabad',   'Gujarat',        'India',   'Ahmedabad, India',    FALSE),
                                                                          ('Jaipur',      'Rajasthan',      'India',   'Jaipur, India',       FALSE),
                                                                          ('Kochi',       'Kerala',         'India',   'Kochi, India',        FALSE),
                                                                          ('Indore',      'Madhya Pradesh', 'India',   'Indore, India',       FALSE),
                                                                          ('Chandigarh',  'Chandigarh',     'India',   'Chandigarh, India',   FALSE);
