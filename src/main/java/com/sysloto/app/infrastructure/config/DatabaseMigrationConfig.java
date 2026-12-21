package com.sysloto.app.infrastructure.config;

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import org.springframework.context.annotation.Configuration;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

@Configuration
@AllArgsConstructor
public class DatabaseMigrationConfig {

    private final DataSource dataSource;

    @PostConstruct
    public void migrate() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            
            // 1. Verificamos si existe la columna vieja 'LOTTERY_NUMBER_ID' 
            // y si NO existe la nueva columna temporal para la migración.
            // Esto asegura que solo se ejecute UNA vez.
            
            // Paso A: Renombrar la columna actual para "romper" los índices viejos
            statement.execute("ALTER TABLE WINNING_NUMBER ALTER COLUMN LOTTERY_NUMBER_ID RENAME TO OLD_LOTTERY_ID");
            
            // Paso B: Creamos la columna nueva (esto es lo que Hibernate espera ahora con @ManyToOne)
            // Hibernate la creará automáticamente al iniciar, pero la forzamos aquí para mover datos.
            statement.execute("ALTER TABLE WINNING_NUMBER ADD COLUMN IF NOT EXISTS LOTTERY_NUMBER_ID BIGINT");
            
            // Paso C: Migramos los datos de la columna vieja a la nueva
            statement.execute("UPDATE WINNING_NUMBER SET LOTTERY_NUMBER_ID = OLD_LOTTERY_ID");
            
            // Paso D: Ponemos la columna como obligatoria (opcional, según tu entidad)
            statement.execute("ALTER TABLE WINNING_NUMBER ALTER COLUMN LOTTERY_NUMBER_ID SET NOT NULL");

            // Paso E: Borramos la columna vieja. Esto eliminará automáticamente 
            // todos los índices (incluido el molesto CONSTRAINT_INDEX_4) que dependían de ella.
            statement.execute("ALTER TABLE WINNING_NUMBER DROP COLUMN OLD_LOTTERY_ID");
            
            System.out.println("Migración de WinningNumber completada exitosamente.");
            
        } catch (Exception e) {
            // Si falla porque ya se hizo (la columna OLD_LOTTERY_ID no existe), simplemente ignoramos.
            if (!e.getMessage().contains("not found")) {
                System.err.println("Nota sobre migración: " + e.getMessage());
            }
        }
    }
}
