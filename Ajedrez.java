// SPDX-License-Identifier: Apache-2.0
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.*;

public class Ajedrez {
    // Mayusculas blancas, minusculas negras y un punto para la casilla vacia.
    static final char VACIA = '.';

    static class Posicion {
        char[] tablero = "rnbqkbnrpppppppp................................PPPPPPPPRNBQKBNR".toCharArray();
        boolean blancas = true;
        int paso = -1;
        int enroques = 15;

        Posicion copiar() {
            Posicion p = new Posicion();
            p.tablero = tablero.clone();
            p.blancas = blancas;
            p.paso = paso;
            p.enroques = enroques;
            return p;
        }

        boolean libre(int desde, int hasta) {
            int avance = 8 * Integer.signum(hasta / 8 - desde / 8)
                         + Integer.signum(hasta % 8 - desde % 8);
            for (int i = desde + avance; i != hasta; i += avance) {
                if (tablero[i] != VACIA) return false;
            }
            return true;
        }

        // Para detectar jaque se pregunta por ataques, no por jugadas legales completas.
        boolean geometria(int desde, int hasta, boolean ataque) {
            if (desde == hasta) return false;
            char pieza = tablero[desde];
            int filas = hasta / 8 - desde / 8;
            int columnas = hasta % 8 - desde % 8;
            int f = Math.abs(filas), c = Math.abs(columnas);
            boolean recta = filas == 0 || columnas == 0;
            switch (Character.toLowerCase(pieza)) {
                case 'n': return f * c == 2;
                case 'b': return f == c && libre(desde, hasta);
                case 'r': return recta && libre(desde, hasta);
                case 'q': return (recta || f == c) && libre(desde, hasta);
                case 'k': return Math.max(f, c) == 1;
                case 'p':
                    int rumbo = Character.isUpperCase(pieza) ? -1 : 1;
                    if (ataque) return c == 1 && filas == rumbo;
                    if (c == 1 && filas == rumbo) return tablero[hasta] != VACIA || hasta == paso;
                    if (c != 0 || tablero[hasta] != VACIA) return false;
                    int inicio = rumbo == -1 ? 6 : 1;
                    return filas == rumbo || filas == 2 * rumbo && desde / 8 == inicio
                        && tablero[desde + 8 * rumbo] == VACIA;
                default: return false;
            }
        }

        boolean atacada(int casilla, boolean porBlancas) {
            for (int i = 0; i < 64; i++) {
                char pieza = tablero[i];
                if (pieza != VACIA && Character.isUpperCase(pieza) == porBlancas
                    && geometria(i, casilla, true)) return true;
            }
            return false;
        }

        boolean jaque(boolean color) {
            char rey = color ? 'K' : 'k';
            for (int i = 0; i < 64; i++) {
                if (tablero[i] == rey) return atacada(i, !color);
            }
            throw new IllegalStateException("Falta un rey");
        }

        boolean permiteEnroque(int desde, int hasta) {
            int casa = blancas ? 60 : 4;
            if (desde != casa || jaque(blancas)) return false;
            int lado = Integer.signum(hasta - desde);
            int permiso = (blancas ? 1 : 4) * (lado == 1 ? 1 : 2);
            int torre = casa + (lado == 1 ? 3 : -4);
            if ((enroques & permiso) == 0 || tablero[torre] != (blancas ? 'R' : 'r')
                || !libre(casa, torre)) return false;
            Posicion cruce = copiar();
            cruce.tablero[casa + lado] = cruce.tablero[casa];
            cruce.tablero[casa] = VACIA;
            return !cruce.jaque(blancas);
        }

        boolean legal(int desde, int hasta) {
            char pieza = tablero[desde], objetivo = tablero[hasta];
            if (pieza == VACIA || Character.isUpperCase(pieza) != blancas
                || Character.toLowerCase(objetivo) == 'k'
                || objetivo != VACIA && Character.isUpperCase(objetivo) == blancas) return false;
            boolean enroque = Character.toLowerCase(pieza) == 'k' && desde / 8 == hasta / 8
                && Math.abs(hasta - desde) == 2;
            if (!(enroque ? permiteEnroque(desde, hasta) : geometria(desde, hasta, false))) return false;
            // Probamos en una copia para deshacer la jugada sin tocar la partida.
            Posicion prueba = copiar();
            prueba.mover(desde, hasta, 'q');
            return !prueba.jaque(blancas);
        }

        boolean promociona(int desde, int hasta) {
            return Character.toLowerCase(tablero[desde]) == 'p' && (hasta < 8 || hasta >= 56);
        }

        void mover(int desde, int hasta, char promocion) {
            char pieza = tablero[desde];
            boolean peon = Character.toLowerCase(pieza) == 'p';
            if (peon && hasta == paso && tablero[hasta] == VACIA && desde % 8 != hasta % 8) {
                tablero[hasta + (blancas ? 8 : -8)] = VACIA;
            }
            if (Character.toLowerCase(pieza) == 'k') {
                enroques &= blancas ? 12 : 3;
                if (Math.abs(hasta - desde) == 2) {
                    int lado = Integer.signum(hasta - desde);
                    int torre = desde + (lado == 1 ? 3 : -4);
                    tablero[desde + lado] = tablero[torre];
                    tablero[torre] = VACIA;
                }
            }
            quitarEnroque(desde);
            quitarEnroque(hasta);
            tablero[hasta] = promociona(desde, hasta)
                ? (blancas ? Character.toUpperCase(promocion) : promocion) : pieza;
            tablero[desde] = VACIA;
            paso = peon && Math.abs(desde - hasta) == 16 ? (desde + hasta) / 2 : -1;
            blancas = !blancas;
        }

        void quitarEnroque(int casilla) {
            switch (casilla) {
                case 63: enroques &= ~1; break;
                case 56: enroques &= ~2; break;
                case 7: enroques &= ~4; break;
                case 0: enroques &= ~8; break;
                default: break;
            }
        }

        boolean hayJugadas() {
            for (int i = 0; i < 64; i++)
                for (int j = 0; j < 64; j++)
                    if (legal(i, j)) return true;
            return false;
        }
    }

    private Posicion partida = new Posicion();
    private final JButton[] casillas = new JButton[64];
    private final JLabel estado = new JLabel();
    private int seleccion = -1;
    private boolean terminada;

    void abrir() {
        JFrame ventana = new JFrame("Ajedrez en Java");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel cuadricula = new JPanel(new GridLayout(8, 8));
        for (int i = 0; i < 64; i++) {
            final int casilla = i;
            JButton boton = new JButton();
            boton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            boton.setOpaque(true);
            boton.addActionListener(evento -> pulsar(casilla));
            casillas[i] = boton;
            cuadricula.add(boton);
        }
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(evento -> {
            partida = new Posicion();
            seleccion = -1;
            actualizar();
        });
        ventana.add(estado, BorderLayout.NORTH);
        ventana.add(cuadricula, BorderLayout.CENTER);
        ventana.add(reiniciar, BorderLayout.SOUTH);
        actualizar();
        ventana.setSize(650, 605);
        ventana.setLocationByPlatform(true);
        ventana.setVisible(true);
    }

    void pulsar(int casilla) {
        if (terminada) return;
        char pieza = partida.tablero[casilla];
        if (pieza != VACIA && Character.isUpperCase(pieza) == partida.blancas) {
            seleccion = seleccion == casilla ? -1 : casilla;
        } else if (seleccion >= 0 && partida.legal(seleccion, casilla)) {
            char promocion = 'q';
            if (partida.promociona(seleccion, casilla)) {
                String[] opciones = {"Dama", "Torre", "Alfil", "Caballo"};
                int elegida = JOptionPane.showOptionDialog(casillas[casilla], "Elige la pieza",
                    "Promocion", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, opciones, opciones[0]);
                if (elegida < 0) return;
                promocion = "qrbn".charAt(elegida);
            }
            partida.mover(seleccion, casilla, promocion);
            seleccion = -1;
        }
        actualizar();
    }

    void actualizar() {
        boolean jaque = partida.jaque(partida.blancas);
        terminada = !partida.hayJugadas();
        String turno = partida.blancas ? "blancas" : "negras";
        estado.setText(terminada ? (jaque ? "Jaque mate a " + turno : "Tablas por ahogado")
            : "Juegan " + turno + (jaque ? " (jaque)" : ""));
        for (int i = 0; i < 64; i++) {
            char pieza = partida.tablero[i];
            JButton boton = casillas[i];
            boton.setText(pieza == VACIA ? "" : String.valueOf(pieza));
            String nombre = "" + (char)('a' + i % 8) + (8 - i / 8);
            boton.setToolTipText(nombre);
            boton.getAccessibleContext().setAccessibleName(nombre + " " + pieza);
            boolean destino = seleccion >= 0 && partida.legal(seleccion, i);
            boton.setBackground(i == seleccion ? new Color(244, 211, 115)
                : destino ? new Color(164, 213, 176)
                : (i / 8 + i % 8) % 2 == 0 ? new Color(249, 239, 213) : new Color(198, 185, 157));
        }
    }

    static int casilla(String s) {
        return (8 - (s.charAt(1) - '0')) * 8 + s.charAt(0) - 'a';
    }

    static void jugar(Posicion p, String desde, String hasta) {
        int i = casilla(desde), j = casilla(hasta);
        exigir(p.legal(i, j), desde + "-" + hasta);
        p.mover(i, j, 'q');
    }

    static Posicion vacia() {
        Posicion p = new Posicion();
        Arrays.fill(p.tablero, VACIA);
        p.enroques = 0;
        return p;
    }

    static void exigir(boolean resultado, String mensaje) {
        if (!resultado) throw new AssertionError(mensaje);
    }

    static long posiciones(Posicion p, int profundidad) {
        if (profundidad == 0) return 1;
        long total = 0;
        for (int i = 0; i < 64; i++) {
            for (int j = 0; j < 64; j++) {
                if (!p.legal(i, j)) continue;
                String opciones = p.promociona(i, j) ? "qrbn" : "q";
                for (char pieza : opciones.toCharArray()) {
                    Posicion siguiente = p.copiar();
                    siguiente.mover(i, j, pieza);
                    total += posiciones(siguiente, profundidad - 1);
                }
            }
        }
        return total;
    }

    static void pruebas() {
        Posicion p = new Posicion();
        exigir(posiciones(p, 1) == 20 && posiciones(p, 2) == 400 && posiciones(p, 3) == 8902,
            "cantidad de posiciones iniciales");
        jugar(p, "f2", "f3"); jugar(p, "e7", "e5"); jugar(p, "g2", "g4"); jugar(p, "d8", "h4");
        exigir(p.jaque(true) && !p.hayJugadas(), "jaque mate");
        p = new Posicion();
        jugar(p, "e2", "e4"); jugar(p, "a7", "a6"); jugar(p, "e4", "e5"); jugar(p, "d7", "d5");
        jugar(p, "e5", "d6");
        exigir(p.tablero[casilla("d5")] == VACIA && p.tablero[casilla("d6")] == 'P', "al paso");
        p = vacia();
        p.tablero[casilla("e1")] = 'K'; p.tablero[casilla("e8")] = 'k';
        p.tablero[casilla("h1")] = 'R'; p.tablero[casilla("f8")] = 'r'; p.enroques = 1;
        exigir(!p.legal(casilla("e1"), casilla("g1")), "enroque por casilla atacada");
        p.tablero[casilla("f8")] = VACIA; jugar(p, "e1", "g1");
        exigir(p.tablero[casilla("f1")] == 'R', "torre del enroque");
        p = vacia();
        p.tablero[casilla("a1")] = 'K'; p.tablero[casilla("h8")] = 'k'; p.tablero[casilla("a7")] = 'P';
        exigir(p.legal(casilla("a7"), casilla("a8")), "promocion legal");
        p.mover(casilla("a7"), casilla("a8"), 'n');
        exigir(p.tablero[casilla("a8")] == 'N', "promocion a caballo");
        p = vacia(); p.blancas = false;
        p.tablero[casilla("h8")] = 'k'; p.tablero[casilla("f7")] = 'K'; p.tablero[casilla("g6")] = 'Q';
        exigir(!p.jaque(false) && !p.hayJugadas(), "ahogado");
        System.out.println("Pruebas correctas: perft 20/400/8902, mate, al paso, enroque, promocion y ahogado.");
    }

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--probar")) pruebas();
        else SwingUtilities.invokeLater(() -> new Ajedrez().abrir());
    }
}
