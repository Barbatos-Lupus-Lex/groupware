create table organization_chart_version(
	organization_chart_version_id BIGINT NOT NULL PRIMARY KEY,
	current_version BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_organization_chart_version_single CHECK (organization_chart_version_id = 1),
	CONSTRAINT ck_organization_chart_version_current CHECK (current_version >= 0)
) ENGINE = InnoDB;

ALTER TABLE organization_chart_version
ADD CONSTRAINT fk_organization_chart_version_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT UPDATE ON groupware.organization_chart_version TO 'GW_APP'@'%';

-- [확인용] SHOW TABLES;
-- [확인용] SHOW INDEX FROM organization_chart_version;


-- [확인용] INSERT INTO organization_chart_version (organization_chart_version_id, current_version, updated_at, updated_by)
-- [확인용] VALUES (1, 0, NOW(6), 1);

-- [확인용] INSERT INTO organization_chart_version (organization_chart_version_id, current_version, updated_at, updated_by)
-- [확인용] VALUES (1, 0, NOW(6), 1);


-- [확인용] INSERT INTO organization_chart_version (organization_chart_version_id, current_version, updated_at, updated_by)
-- [확인용] VALUES (2, 0, NOW(6), 1);

-- [확인용] select * from organization_chart_version;