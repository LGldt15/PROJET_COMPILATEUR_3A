import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import org.antlr.runtime.TokenStream;
import org.antlr.v4.parse.ANTLRParser.finallyClause_return;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

import Asm.Program;

public class Main {
	public static void main(String[] args) {
		File input = new File("projet_compil_etu/input");
		Path path = input.toPath();
		grammarTCLLexer lexer;
		try {
		lexer = new grammarTCLLexer(CharStreams.fromPath(path)); // analyse lexicale du fichier input
		} catch(IOException exception) {
			System.out.println("Le fichier input n'a pas pu être ouvert par ANTLR");
			return;
		}
		CommonTokenStream tokens = new CommonTokenStream(lexer); // récupération des terminaux
		
		
		grammarTCLParser parser = new grammarTCLParser(tokens); // constructeur de l'analyseur syntaxique
		grammarTCLParser.MainContext tree = parser.main(); // création de l'AST
		
		TyperVisitor visitor = new TyperVisitor();
		
		visitor.visit(tree);
		
	}
};
