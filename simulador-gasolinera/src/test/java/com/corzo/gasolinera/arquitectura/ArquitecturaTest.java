package com.corzo.gasolinera.arquitectura;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica las reglas de dependencia de MVVM revisando los imports del código fuente:
 * View -> ViewModel -> Model.
 */
class ArquitecturaTest {

    private static final Path RAIZ = Path.of("src", "main", "java", "com", "corzo", "gasolinera");

    private static List<String> importsInvalidos(String paquete, List<String> prohibidos) throws IOException {
        List<String> problemas = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(RAIZ.resolve(paquete))) {
            for (Path archivo : archivos.filter(p -> p.toString().endsWith(".java")).toList()) {
                for (String linea : Files.readAllLines(archivo)) {
                    String l = linea.trim();
                    if (!l.startsWith("import ")) {
                        continue;
                    }
                    for (String prohibido : prohibidos) {
                        if (l.startsWith("import " + prohibido) || l.startsWith("import static " + prohibido)) {
                            problemas.add(archivo.getFileName() + ": " + l);
                        }
                    }
                }
            }
        }
        return problemas;
    }

    @Test
    void elModeloNoImportaJavaFxNiFxglNiCapasSuperiores() throws IOException {
        List<String> problemas = importsInvalidos("model", List.of(
                "javafx", "com.almasb", "com.corzo.gasolinera.viewmodel", "com.corzo.gasolinera.view",
                "com.corzo.gasolinera.app"));
        assertTrue(problemas.isEmpty(), "El modelo tiene dependencias prohibidas: " + problemas);
    }

    @Test
    void elViewModelNoImportaFxglNiJavaFxScene() throws IOException {
        List<String> problemas = importsInvalidos("viewmodel", List.of(
                "com.almasb", "javafx.scene", "javafx.stage", "com.corzo.gasolinera.view",
                "com.corzo.gasolinera.app"));
        assertTrue(problemas.isEmpty(), "El ViewModel tiene dependencias prohibidas: " + problemas);
    }
}
