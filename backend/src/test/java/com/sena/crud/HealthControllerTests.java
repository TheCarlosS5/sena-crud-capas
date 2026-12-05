package com.sena.crud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sena.crud.controller.HealthController;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class HealthControllerTests {

    @Test
    void informaFalloCuandoLaConexionNoEsValida() throws SQLException {
        var source = mock(DataSource.class);
        var connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(false);

        var response = new HealthController(source).health();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("status", "DOWN");
        verify(connection).close();
    }

    @Test
    void informaFalloSinExponerDetallesDePostgres() throws SQLException {
        var source = mock(DataSource.class);
        when(source.getConnection()).thenThrow(new SQLException("detalle privado"));

        var response = new HealthController(source).health();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("status", "DOWN")
                .containsEntry("message", "No hay conexión con PostgreSQL.");
    }
}
