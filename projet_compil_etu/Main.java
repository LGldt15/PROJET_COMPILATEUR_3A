import java.io.File;

import Asm.Program;

public class Main {
	public static void main(String[] args) {
		File input = new File("input");
		String s = input.toString();
		grammarTCLLexer lexer = new grammarTCLLexer(CharStreams.fromString(s)); // analyse lexicale de la String s
		CommonTokenStream tokens = new CommonTokenStream(lexer); // récupération des terminaux
		
		grammarTCLParser parser = new grammarTCLParser(tokens); // constructeur de l'analyseur syntaxique
		grammarTCLParser.MainContext tree = parser.main(); // création de l'AST
		
		TyperVisitor visitor = new TyperVisitor();
		

		Program code = visitor.visit(tree);
	}
};
