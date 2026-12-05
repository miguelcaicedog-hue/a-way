package com.away.core.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class SecretosBasePostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String CLAVE_MAESTRA = "M3gM1812";

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String llave = environment.getProperty("APP_CIFRADO_LLAVE");
        if (llave == null || llave.trim().isEmpty()) {
            throw new IllegalStateException("Falta la variable APP_CIFRADO_LLAVE");
        }
        String directorio = environment.getProperty("app.secretos.directorio");
        if (directorio == null || directorio.trim().isEmpty()) {
            throw new IllegalStateException("Falta el directorio de secretos de la base");
        }
        try {
            Path dir = Files.createDirectories(Path.of(directorio));
            Path master = dir.resolve("masterkey");
            Path propiedades = dir.resolve("bd.properties");
            if (Files.notExists(master) || Files.notExists(propiedades)) {
                crear(llave, master, propiedades, environment);
            }
            String maestra = CifradoSecretos.descifrarTexto(llave.trim(), Files.readAllBytes(master));
            Properties datos = new Properties();
            try (Reader reader = Files.newBufferedReader(propiedades, StandardCharsets.UTF_8)) {
                datos.load(reader);
            }
            String nombre = descifrar(maestra, datos, "nombre");
            String usuario = descifrar(maestra, datos, "usuario");
            String clave = descifrar(maestra, datos, "clave");
            String host = environment.getProperty("app.datasource.host", "localhost");
            String puerto = environment.getProperty("app.datasource.port", "5432");
            Map<String, Object> mapa = new HashMap<>();
            mapa.put("spring.datasource.url", "jdbc:postgresql://" + host + ":" + puerto + "/" + nombre);
            mapa.put("spring.datasource.username", usuario);
            mapa.put("spring.datasource.password", clave);
            environment.getPropertySources().addFirst(new MapPropertySource("secretos-base", mapa));
        } catch (IOException | GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudieron leer los secretos de la base", exception);
        }
    }

    private static void crear(String llave, Path master, Path propiedades, ConfigurableEnvironment environment)
            throws IOException, GeneralSecurityException {
        String url = environment.getProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/away");
        String nombre = nombreDe(url);
        String usuario = environment.getProperty("spring.datasource.username", "away");
        String clave = environment.getProperty("spring.datasource.password");
        if (clave == null || clave.isEmpty()) {
            throw new IllegalStateException("Falta la clave de la base para crear bd.properties");
        }
        Files.write(master, CifradoSecretos.cifrar(llave.trim(), CLAVE_MAESTRA));
        Properties datos = new Properties();
        datos.setProperty("nombre", cifrar(CLAVE_MAESTRA, nombre));
        datos.setProperty("usuario", cifrar(CLAVE_MAESTRA, usuario));
        datos.setProperty("clave", cifrar(CLAVE_MAESTRA, clave));
        try (Writer writer = Files.newBufferedWriter(propiedades, StandardCharsets.UTF_8)) {
            datos.store(writer, null);
        }
    }

    private static String nombreDe(String url) {
        int barra = url.lastIndexOf('/');
        String nombre = barra >= 0 && barra < url.length() - 1 ? url.substring(barra + 1) : "away";
        int consulta = nombre.indexOf('?');
        return consulta >= 0 ? nombre.substring(0, consulta) : nombre;
    }

    private static String cifrar(String llave, String texto) throws GeneralSecurityException {
        return Base64.getEncoder().encodeToString(CifradoSecretos.cifrar(llave, texto));
    }

    private static String descifrar(String llave, Properties datos, String campo) throws GeneralSecurityException {
        String valor = datos.getProperty(campo);
        if (valor == null || valor.trim().isEmpty()) {
            throw new GeneralSecurityException("Falta " + campo + " en bd.properties");
        }
        return CifradoSecretos.descifrarTexto(llave, Base64.getDecoder().decode(valor.trim()));
    }
}
