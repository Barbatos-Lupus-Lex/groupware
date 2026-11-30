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
