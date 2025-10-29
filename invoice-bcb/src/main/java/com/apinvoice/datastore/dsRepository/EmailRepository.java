package com.apinvoice.datastore.dsRepository;

import com.apinvoice.datastore.dsModel.EmailModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import java.sql.SQLException;
import java.util.List;

public class EmailRepository extends OrmLiteRepository<EmailModel> {
    public EmailRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, EmailModel.class);

    }

    public List<EmailModel> getAll() {
        return findAll();
    }

    public String getByName(String name, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns("value")
                .where()
                .like("name", name)
                .query().get(0).getValue();
    }
}
