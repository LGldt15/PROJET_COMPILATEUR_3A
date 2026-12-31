package Alloc_de_registres;

import Graph.OrientedGraph;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TestLV {
    public static void main(String[] args) {
        String chemin = "./Alloc_de_registres/test.asm";
        if (args.length > 0) {
            chemin = args[0];
        }

        OrientedGraph<Bloc> g = new GrapheFlotControle(chemin).getGraphe();

        List<Map<Bloc, Set<String>>> res = calculLV.calculLV(g);

        for (Bloc bloc  : g.getVertices()) {
            System.out.println("B" + bloc.id() + " : " + bloc);
            System.out.print("   Successeurs :");
            for (Bloc suivant : g.getOutNeighbors(bloc)) {
                System.out.print(" B" + suivant.id());
            }
            System.out.println();
            System.out.println("   LVentry = " + res.get(0).get(bloc));
            System.out.println("   LVexit  = " + res.get(1).get(bloc));
        }
    }
}