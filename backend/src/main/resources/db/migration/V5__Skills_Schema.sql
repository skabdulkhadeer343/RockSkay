
-- ============================================================================
-- SKILLS  (master / reference table)
-- BIGINT IDENTITY — reference data, not a domain/security entity.
-- Seeded in V3. Users pick from this list or suggest new entries.
-- is_active = FALSE disables a skill without deleting it.
-- ============================================================================

CREATE TABLE skills (
                        id         BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        name       VARCHAR(100) NOT NULL UNIQUE,
                        category   VARCHAR(50),
                        is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                        created_by UUID,
                        updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                        updated_by UUID
);


-- ============================================================================
-- INDEXES
-- ============================================================================


-- skills
CREATE INDEX idx_skills_name      ON skills(name);
CREATE INDEX idx_skills_is_active ON skills(is_active);



-- ============================================================================
-- SEED
-- ============================================================================

INSERT INTO skills (name, category) VALUES

                                        -- Programming Languages
                                        ('Java',               'Programming'),
                                        ('C',                  'Programming'),
                                        ('C#',                 'Programming'),
                                        ('Python',             'Programming'),
                                        ('JavaScript',         'Programming'),
                                        ('TypeScript',         'Programming'),
                                        ('Kotlin',             'Programming'),
                                        ('Go',                 'Programming'),
                                        ('C++',                'Programming'),
                                        ('Rust',               'Programming'),
                                        ('Swift',              'Programming'),
                                        ('PHP',                'Programming'),
                                        ('Ruby',               'Programming'),
                                        ('Scala',              'Programming'),

                                        -- Frameworks & Libraries
                                        ('Spring Boot',        'Framework'),
                                        ('React',              'Framework'),
                                        ('Angular',            'Framework'),
                                        ('Vue.js',             'Framework'),
                                        ('Next.js',            'Framework'),
                                        ('Django',             'Framework'),
                                        ('FastAPI',            'Framework'),
                                        ('Node.js',            'Framework'),
                                        ('Express.js',         'Framework'),
                                        ('Flutter',            'Framework'),

                                        -- Databases
                                        ('PostgreSQL',         'Database'),
                                        ('MySQL',              'Database'),
                                        ('MongoDB',            'Database'),
                                        ('Redis',              'Database'),
                                        ('Elasticsearch',      'Database'),
                                        ('Cassandra',          'Database'),
                                        ('SQLite',             'Database'),

                                        -- Cloud
                                        ('AWS',                'Cloud'),
                                        ('Azure',              'Cloud'),
                                        ('GCP',                'Cloud'),

                                        -- DevOps & Infrastructure
                                        ('Docker',             'DevOps'),
                                        ('Kubernetes',         'DevOps'),
                                        ('CI/CD',              'DevOps'),
                                        ('Terraform',          'DevOps'),
                                        ('Jenkins',            'DevOps'),
                                        ('GitHub Actions',     'DevOps'),
                                        ('Linux',              'DevOps'),

                                        -- Architecture & Practices
                                        ('Microservices',      'Architecture'),
                                        ('System Design',      'Architecture'),
                                        ('REST APIs',          'Architecture'),
                                        ('GraphQL',            'Architecture'),
                                        ('Git',                'Architecture'),

                                        -- Data & ML
                                        ('Machine Learning',   'Data & ML'),
                                        ('Deep Learning',      'Data & ML'),
                                        ('Apache Kafka',       'Data & ML'),
                                        ('Apache Spark',       'Data & ML'),
                                        ('TensorFlow',         'Data & ML'),
                                        ('PyTorch',            'Data & ML');
