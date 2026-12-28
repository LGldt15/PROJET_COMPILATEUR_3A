package Alloc_de_registres;

import Graph.OrientedGraph; 
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class calculLV {
    public static List<Map<List<String>, Set<String>>> calculLV (OrientedGraph<List<String>> g) {

        Map<List<String>, Set<String>> gen = new HashMap<>();
        Map<List<String>, Set<String>> kill = new HashMap<>();
        Map<List<String>, Set<String>> entry = new HashMap<>();
        Map<List<String>, Set<String>> exit = new HashMap<>();

        for (List<String> bloc : g.getVertices()) {
            gen.put(bloc, new TreeSet<>());
            kill.put(bloc, new TreeSet<>());
            entry.put(bloc, new TreeSet<>());
            exit.put(bloc, new TreeSet<>());
 
            for (String ligne : bloc) {
                String[] mots = ligne.trim().split("[\\s,]+");
                switch (mots[0]) {
                    case "ADD": case "SUB": case "MUL": case "DIV":
                    case "AND": case "OR": case "XOR":
                    case "NAND": case "NOR": case "XAND": // Rd Ra Rb
                        lire(mots[2], gen.get(bloc), kill.get(bloc));
                        lire(mots[3], gen.get(bloc), kill.get(bloc));
                        kill.get(bloc).add(mots[1]);
                        break;
                    case "ADDi": case "SUBi": case "MULi": case "DIVi": // Rd Ra constante
                    case "NOT":                                         // Rd Ra
                        lire(mots[2], gen.get(bloc), kill.get(bloc)); 
                        kill.get(bloc).add(mots[1]);
                        break;
                    case "JMPEQU": case "JMPSUP": case "JMPINF": // Ra Rb cible
                        lire(mots[1], gen.get(bloc), kill.get(bloc));
                        lire(mots[2], gen.get(bloc), kill.get(bloc));
                        break;
                    case "JMP":
                        break;
                    default:
                        throw new IllegalArgumentException("Instruction inconnue : " + ligne);
                }
            }
        }

        boolean change = true;
        while (change) {
            change = false;
            for (List<String> bloc : g.getVertices()) {
                Set<String> sortie = new TreeSet<>();
                for (List<String> suivant : g.getOutNeighbors(bloc)) {
                    sortie.addAll(entry.get(suivant));
                }
                Set<String> entree = new TreeSet<>(sortie);
                entree.removeAll(kill.get(bloc));
                entree.addAll(gen.get(bloc));
 
                if (!sortie.equals(exit.get(bloc)) || !entree.equals(entry.get(bloc))) {
                    exit.put(bloc, sortie);
                    entry.put(bloc, entree);
                    change = true;
                }
            }
        }
        return List.of(entry, exit);
    }

    private static void lire(String registre, Set<String> gen, Set<String> kill) {
        if (!kill.contains(registre)) {
            gen.add(registre);
        }
    }
}