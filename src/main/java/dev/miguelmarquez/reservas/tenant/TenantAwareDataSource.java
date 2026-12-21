package dev.miguelmarquez.reservas.tenant;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DelegatingDataSource;

/**
 * Cada vez que la aplicación pide una conexión al pool, fija la variable de sesión
 * {@code app.tenant_id}. Las políticas RLS de PostgreSQL usan ese valor para filtrar filas.
 * Si no hay tenant, se fija una cadena vacía y las tablas protegidas no devuelven nada.
 */
public class TenantAwareDataSource extends DelegatingDataSource {

    public TenantAwareDataSource(DataSource target) {
        super(target);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return applyTenant(super.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return applyTenant(super.getConnection(username, password));
    }

    static void setTenant(Connection connection, UUID tenantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("select set_config('app.tenant_id', ?, false)")) {
            ps.setString(1, tenantId == null ? "" : tenantId.toString());
            ps.execute();
        }
    }

    private Connection applyTenant(Connection connection) throws SQLException {
        try {
            setTenant(connection, TenantContext.get().orElse(null));
            return connection;
        } catch (SQLException ex) {
            connection.close();
            throw ex;
        }
    }
}
