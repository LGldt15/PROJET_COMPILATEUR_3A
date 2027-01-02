package Alloc_de_registres;

import Graph.Graph;
import Graph.OrientedGraph;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class GrapheFlotControle {
    private OrientedGraph<Bloc> graphe;
    private final String chemin;
    private List<String> lignes;
    private static final boolean DEBUG = true;
    private static final int INDICE_PREMIERE_LIGNE = 1;

    public GrapheFlotControle(String chemin) {
        this.chemin = chemin;
        graphe = new OrientedGraph<Bloc>();
        if (lireFichier()) {
            Set<Integer> premierElementBloc = new TreeSet<>(); //Un set pour éviter les doublons qu'on aurait avec un ArrayList
            premierElementBloc.add(0);
            // 1. Calcul des indices des premiers éléments de blocs
            for (int i = 0; i < lignes.size(); i++) {
                String[] ligne = lireLigne(i).strip().split("\\s+");
                if (ligne[0].charAt(0) == 'J') {
                    if (lireLigne(i + 1) != null) {
                        premierElementBloc.add(i + 1);
                    }
                    int indiceSautLigne = ligne[0].equals("JMP") ? 1 : 3;
                    premierElementBloc.add(Integer.parseInt(ligne[indiceSautLigne]) - INDICE_PREMIERE_LIGNE); //Il faut enlever 1 car dans le code les lignes sont comptées à partir de 1 et pas 0
                }
            }
            if (DEBUG) {System.out.println(premierElementBloc);}
            // 2. Découpage en blocs selon les indices de l'etape 1
            List<List<String>> blocs = new ArrayList<>();
            List<String> blocsTmp = new ArrayList<>();
            for (int i = 0; i < lignes.size(); i++) {
                if (i == 0 || !premierElementBloc.contains(i)) {
                    blocsTmp.add(lireLigne(i));
                } else {
                    blocs.add(blocsTmp);
                    blocsTmp = new ArrayList<>();
                    blocsTmp.add(lireLigne(i));
                }
            }
            blocs.add(blocsTmp);
            // 3. Creation des noeuds
            Map<Integer, Bloc> corres = new HashMap<>();
            List<Bloc> noeuds = new ArrayList<>();
            int ligne = 0;
            for (int i = 0; i < blocs.size(); i++) {
                Bloc bloc = new Bloc(i, blocs.get(i));
                noeuds.add(bloc);
                corres.put(ligne, bloc);
                graphe.addVertex(bloc);
                ligne += blocs.get(i).size();
            }
            // 4. Arêtes
            for (int i = 0; i < noeuds.size(); i++) {
                Bloc bloc = noeuds.get(i);
                String[] derniereLigne = bloc.lignes().get(bloc.lignes().size() - 1).strip().split("\\s+");
                if (derniereLigne[0].equals("JMP")) {
                    graphe.addEdge(bloc, corres.get(Integer.parseInt(derniereLigne[1]) - INDICE_PREMIERE_LIGNE));
                } else {
                    if (derniereLigne[0].charAt(0) == 'J') {
                        graphe.addEdge(bloc, corres.get(Integer.parseInt(derniereLigne[3]) - INDICE_PREMIERE_LIGNE));
                    }
                    if (i + 1 < blocs.size()) {
                        graphe.addEdge(bloc, noeuds.get(i + 1));
                    }
                }
            }
        }
    }

    private boolean lireFichier() { //Retourne false si le fichier est vide
        try {
            lignes = Files.readAllLines(Path.of(chemin));
            return  !lignes.isEmpty();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String lireLigne(int n) {
        if (n >= lignes.size()) {
            return null;
        }
        return lignes.get(n);
    }

    public OrientedGraph<Bloc> getGraphe() {
        return graphe;
    }

    static void main(String[] args) {
        GrapheFlotControle test = new GrapheFlotControle("./Alloc_de_registres/test.asm");
    }
}