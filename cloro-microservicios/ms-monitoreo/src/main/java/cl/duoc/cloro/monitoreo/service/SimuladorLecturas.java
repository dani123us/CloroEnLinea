package cl.duoc.cloro.monitoreo.service;

import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Simula los sensores de cloro (respuesta 11 del caso: datos simulados).
 * Aproximadamente: 75 % normales, 15 % advertencia y 10 % críticos.
 */
@Component
public class SimuladorLecturas {

    private final Random random = new Random();

    public double generarValor() {
        double sorteo = random.nextDouble();
        double valor;
        if (sorteo < 0.75) valor = entre(3.0, 5.0);          // normal
        else if (sorteo < 0.83) valor = entre(2.0, 2.99);    // advertencia baja
        else if (sorteo < 0.90) valor = entre(5.01, 6.0);    // advertencia alta
        else if (sorteo < 0.95) valor = entre(0.8, 1.99);    // crítico bajo
        else valor = entre(6.01, 7.5);                       // crítico alto
        return Math.round(valor * 100) / 100.0;
    }

    private double entre(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }
}
