package com.apinvoice.datastore.dsRepository;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.ConfigModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ConfigRepository extends OrmLiteRepository<ConfigModel> {

    @Inject
    public ConfigRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, ConfigModel.class);
    }

    public List<ConfigModel> getAll() {
        return findAll();
    }

    public String getByName(String name, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.VALUE)
                .where()
                .like(Constants.NAME, name)
                .query().get(0).getConfigValue();
    }

    public Map<String, String> getConfigurationMap() {
        try {
            return this.getDao().queryForAll().stream().collect(Collectors.toMap(ConfigModel::getConfigName, ConfigModel::getConfigValue));
        } catch (SQLException e) {
            throw new RuntimeException("Exception occurred in config ds:" + e);
        }
    }
}