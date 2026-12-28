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

        OrientedGraph<List<String>> g = new GrapheFlotControle(chemin).getGraphe();

        List<Map<List<String>, Set<String>>> res = calculLV.calculLV(g);

        List<List<String>> blocs = g.getVertices();
        for (int i = 0; i < blocs.size(); i++) {
            List<String> bloc = blocs.get(i);
            System.out.println("B" + i + " : " + bloc);
            System.out.print("   successeurs :");
            for (List<String> suivant : g.getOutNeighbors(bloc)) {
                for (int j = 0; j < blocs.size(); j++) {
                    if (blocs.get(j) == suivant) {
                        System.out.print(" B" + j);
                    }
                }
            }
            System.out.println();
            System.out.println("   LVentry = " + res.get(0).get(bloc));
            System.out.println("   LVexit  = " + res.get(1).get(bloc));
        }
    }
}