import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;

import Asm.CondJump;
import Asm.JumpCall;
import Asm.Mem;
import Asm.Program;
import Asm.Ret;
import Asm.UAL;
import Asm.UALi;
import Asm.IO;
import Type.Type;
import Type.ArrayType;
import Type.UnknownType;

public class CodeGenerator extends AbstractParseTreeVisitor<Program> implements grammarTCLVisitor<Program> {

    // constantes registre
    private static final int SP = 0;
    private static final int R1 = 1;
    private static final int R2 = 2;
    private int J = 0;
    private static final int TAILLE_BLOC = 20; // taille des intervalles de tableau
    private static final int TP = 5; // prochaine case libre tableau p

    private int nbRegistres = 7;

    private static class Variable {
        int reg;
        Type type;
    }

    private Deque<Map<String, Variable>> blocs = new ArrayDeque<>(List.of(new HashMap<>()));
    private Map<UnknownType, Type> types;

    /**
     * Constructeur
     * 
     * @param types types de chaque variable du code source
     */
    public CodeGenerator(Map<UnknownType, Type> types) {
        this.types = types;
    }

    @Override
    public Program visitNegation(grammarTCLParser.NegationContext ctx) {
        Program prog = new Program();

        prog.addInstructions(visit(ctx.expr()));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UALi(UALi.Op.XOR, R1, R1, 1));// comm c'est un boolean il vaus 0 ou 1 donc XOR avec 1 l
                                                              // inverse
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }

    @Override
    public Program visitComparison(grammarTCLParser.ComparisonContext ctx) {

        Program prog = new Program();
        CondJump.Op op;
        switch (ctx.op.getText()) {
            case "<":
                op = CondJump.Op.JINF;
                break;
            case ">":
                op = CondJump.Op.JSUP;
                break;
            case "<=":
                op = CondJump.Op.JIEQ;
                break;
            case ">=":
                op = CondJump.Op.JSEQ;
                break;
            case "==":
                op = CondJump.Op.JEQU; // sert a rien ici ca appele par visitEquality()
                break;
            case "!=":
                op = CondJump.Op.JNEQ;// sert a rien ici ca appele par visitEquality()
                break;

            default:
                throw new UnsupportedOperationException("Not a valid comparisaon operator");
        }
        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, 1));
        prog.addInstruction(new CondJump(op, R1, R2, "JUMP" + Integer.toString(J)));

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new Mem(Mem.Op.ST, 3, SP));

        prog.addInstruction(new Mem("JUMP" + Integer.toString(J), Mem.Op.ST, 3, SP));

        J++;
        return prog;
    }

    @Override
    public Program visitOr(grammarTCLParser.OrContext ctx) {
        Program prog = new Program();

        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP));
        prog.addInstruction(new UAL(UAL.Op.OR, R1, R1, R2));// comm c'est un boolean il vaus 0 ou 1 donc XOR avec 1 l
                                                            // inverse
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));

        return prog;
    }

    @Override
    public Program visitOpposite(grammarTCLParser.OppositeContext ctx) {
        Program prog = new Program();

        prog.addInstructions(visit(ctx.expr()));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UAL(UAL.Op.XOR, R2, R2, R2));
        prog.addInstruction(new UAL(UAL.Op.SUB, R2, R2, R1));
        prog.addInstruction(new Mem(Mem.Op.ST, R2, SP));
        return prog;
    }

    @Override
    public Program visitInteger(grammarTCLParser.IntegerContext ctx) {
        Program prog = new Program();
        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
        prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, Integer.parseInt(ctx.INT().getText())));
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }

    @Override
    public Program visitTab_access(grammarTCLParser.Tab_accessContext ctx) {
        Program prog = new Program();
        prog.addInstructions(visit(ctx.expr(0))); // empile p
        prog.addInstructions(visit(ctx.expr(1))); // empile i

        String boucle = "TAB_LOOP" + J;
        String fin = "TAB_END" + J;
        J++;

        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP)); // R2 = i
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP)); // R1 = p
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, 1)); // R1 = premier bloc

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, TAILLE_BLOC)); // R3 = 10

        // si i < 10, on est dans le bon bloc
        prog.addInstruction(new CondJump(boucle, CondJump.Op.JINF, R2, 3, fin));
        prog.addInstruction(new UALi(UALi.Op.ADD, 4, R1, TAILLE_BLOC)); // case "suivant"
        prog.addInstruction(new Mem(Mem.Op.LD, R1, 4)); // bloc suivant
        prog.addInstruction(new UALi(UALi.Op.SUB, R2, R2, TAILLE_BLOC));
        prog.addInstruction(new JumpCall(JumpCall.Op.JMP, boucle));

        prog.addInstruction(new UAL(fin, UAL.Op.ADD, R1, R1, R2)); // adresse de t[i]
        prog.addInstruction(new Mem(Mem.Op.LD, R1, R1)); // R1 = t[i]
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP)); // au sommet de la pile
        return prog;
    }

    @Override
    public Program visitBrackets(grammarTCLParser.BracketsContext ctx) {
        return visit(ctx.expr());
    }

    // LINA

    @Override
    public Program visitCall(grammarTCLParser.CallContext ctx) {
        Program prog = new Program();
        List<Integer> aSave = new ArrayList<>();
        String nom = ctx.VAR().getText();
        int n = ctx.expr().size();

        for (Map<String,Variable> bloc : blocs) {
            for(Variable v : bloc.values()){
                aSave.add(v.reg);

            }
        }

        for (int i = 0; i < aSave.size(); i++) {
            prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
            prog.addInstruction(new Mem(Mem.Op.ST, aSave.get(i) , SP));
        }
        //empil args
        for (int i = 0; i < n; i++) {
            prog.addInstructions(visit(ctx.expr(i)));
        }
        //appel fct
        prog.addInstruction(new JumpCall(JumpCall.Op.CALL, nom));

        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));

        //depil
        for (int i = aSave.size()-1; i >=0; i--) {
            prog.addInstruction(new Mem(Mem.Op.LD, aSave.get(i), SP));
            prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));
            
        }

        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.ST, R1 , SP));
        
        return prog;
    }

    @Override
    public Program visitBoolean(grammarTCLParser.BooleanContext ctx) {
        int val = 0; // defaut false
        Program prog = new Program();
        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
        prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
        if (ctx.getText().equals("true")) {
            val = 1;
        }
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, val));
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }

    @Override
    public Program visitAnd(grammarTCLParser.AndContext ctx) {
        Program prog = new Program();
        String end = "END" + J;
        J++;

        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UAL(UAL.Op.XOR, R2, R2, R2));
        prog.addInstruction(new CondJump(CondJump.Op.JEQU, R1, R2, end));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new UALi(end, UALi.Op.ADD, SP, SP, 0));

        return prog;
    }

    @Override
    public Program visitVariable(grammarTCLParser.VariableContext ctx) {
        Program prog = new Program();
        String nom = ctx.VAR().getText();

        Variable v = null;
        for (Map<String,Variable> bloc : blocs) {
            if(v == null){
                v=bloc.get(nom);
            }
        }
        if (v==null) {
            throw new UnsupportedOperationException("Unimplemented method 'visitVariable' " + nom);

        }
        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));

        prog.addInstruction(new Mem(Mem.Op.ST, v.reg , SP));
        

        return prog;
    }

    @Override

    public Program visitMultiplication(grammarTCLParser.MultiplicationContext ctx) {
        Program prog = new Program();
        String operateur = ctx.op.getText();

        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));

        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP)); // R1 = droite
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP)); // R2 = gauche

        if (operateur.equals("*")) {
            prog.addInstruction(new UAL(UAL.Op.MUL, 3, R2, R1));
        } else {
            String fin = "DIV_END" + J;
            J++;
            // gestion de l arrondi si signes differents
            prog.addInstruction(new UAL(UAL.Op.DIV, 3, R2, R1));
            prog.addInstruction(new UAL(UAL.Op.MUL, 4, 3, R1));
            prog.addInstruction(new CondJump(CondJump.Op.JEQU, 4, R2, fin));
            prog.addInstruction(new UAL(UAL.Op.XOR, 4, R2, R1));
            prog.addInstruction(new UAL(UAL.Op.XOR, 6, 6, 6));
            prog.addInstruction(new CondJump(CondJump.Op.JSEQ, 4, 6, fin));
            prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, 1));
            prog.addInstruction(new UALi(fin, UALi.Op.ADD, 3, 3, 0));

            if (operateur.equals("%")) {
                prog.addInstruction(new UAL(UAL.Op.MUL, 4, 3, R1));
                prog.addInstruction(new UAL(UAL.Op.SUB, 3, R2, 4));
            }
        }

        prog.addInstruction(new Mem(Mem.Op.ST, 3, SP));
        return prog;
    }

    @Override
    public Program visitEquality(grammarTCLParser.EqualityContext ctx) {

        Program prog = new Program();
        CondJump.Op op;
        switch (ctx.op.getText()) {
            case "==":
                op = CondJump.Op.JEQU;
                break;
            case "!=":
                op = CondJump.Op.JNEQ;
                break;
            default:
                throw new UnsupportedOperationException("Unimplemented method 'visitEquality'");
        }
        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, 1));
        prog.addInstruction(new CondJump(op, R1, R2, "JUMP" + Integer.toString(J)));
        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new Mem("JUMP" + Integer.toString(J), Mem.Op.ST, 3, SP));

        J++;

        return prog;
    }

    @Override
    public Program visitTab_initialization(grammarTCLParser.Tab_initializationContext ctx) {
        Program prog = new Program();
        int n = ctx.expr().size();
        int nbBlocs = Math.max(1, (n + TAILLE_BLOC - 1) / TAILLE_BLOC); // au moins 1
        int taille = 1 + nbBlocs * (TAILLE_BLOC + 1);

        for (int i = 0; i < n; i++) {
            prog.addInstructions(visit(ctx.expr(i)));
        }
        // init a 0
        prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
        for (int c = 0; c < taille; c++) {
            prog.addInstruction(new UALi(UALi.Op.ADD, R2, TP, c));
            prog.addInstruction(new Mem(Mem.Op.ST, R1, R2));
        }
        // depile derniere a premiere
        for (int k = n - 1; k >= 0; k--) {
            prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));
            prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R2, TP, 1 + k + k / TAILLE_BLOC));
            prog.addInstruction(new Mem(Mem.Op.ST, R1, R2));
        }
        // lier les blocs
        for (int b = 1; b < nbBlocs; b++) {
            prog.addInstruction(new UALi(UALi.Op.ADD, R2, TP, b * (TAILLE_BLOC + 1)));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, R2, 1));
            prog.addInstruction(new Mem(Mem.Op.ST, R1, R2));
        }
        // longueur dans p
        prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, n));
        prog.addInstruction(new Mem(Mem.Op.ST, R1, TP));
        // empile et tp++
        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.ST, TP, SP));
        prog.addInstruction(new UALi(UALi.Op.ADD, TP, TP, taille));
        return prog;
    }

    // lina fin
    @Override
    public Program visitAddition(grammarTCLParser.AdditionContext ctx) {
        Program prog = new Program();
        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));

        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP)); // R2 = droite
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP)); // R1 = gauche
        if (ctx.op.getText().equals("+")) {
            prog.addInstruction(new UAL(UAL.Op.ADD, R1, R1, R2));
        } else {
            prog.addInstruction(new UAL(UAL.Op.SUB, R1, R1, R2));
        }
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }

    @Override
    public Program visitBase_type(grammarTCLParser.Base_typeContext ctx) {

        return new Program();
    }

    @Override
    public Program visitTab_type(grammarTCLParser.Tab_typeContext ctx) {

        return new Program();
    }

    @Override
    public Program visitDeclaration(grammarTCLParser.DeclarationContext ctx) {
        Program prog = new Program();
        String nom = ctx.VAR().getText();
        if (ctx.expr() != null) {
            prog.addInstructions(visit(ctx.expr()));
        }

        if (blocs.peek().containsKey(nom)) {
            throw new RuntimeException("Variable déjà déclarée dans ce bloc : " + nom);
        }
        Variable v = new Variable();
        v.reg = nbRegistres++;
        v.type = types.get(new UnknownType(ctx.VAR()));
        if (v.type == null) {
            throw new RuntimeException("Type inconnu pour la variable : " + nom);
        }
        blocs.peek().put(nom, v);

        if (ctx.expr() != null) {
            // la valeur est au sommet de la pile
            prog.addInstruction(new Mem(Mem.Op.LD, v.reg, SP));
            prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        } else if (v.type instanceof ArrayType) {
            // tableau vide : longueur 20 cases et "suivant" tout à 0
            prog.addInstruction(new UALi(UALi.Op.ADD, v.reg, TP, 0));
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            for (int k = 0; k < TAILLE_BLOC + 2; k++) {
                prog.addInstruction(new Mem(Mem.Op.ST, R1, TP));
                prog.addInstruction(new UALi(UALi.Op.ADD, TP, TP, 1));
            }
        } else {
            prog.addInstruction(new UAL(UAL.Op.XOR, v.reg, v.reg, v.reg));
        }
        return prog;
    }

    @Override
    public Program visitPrint(grammarTCLParser.PrintContext ctx) {
        Program prog = new Program();
        int profondeur = 0;
        // on cherche la variable du bloc le plus interne au plus externe
        String nom = ctx.VAR().getText();
        Variable v = null;
        for (Map<String, Variable> bloc : blocs) {
            if (v == null) {
                v = bloc.get(nom);
            }
        }
        if (v == null) {
            throw new RuntimeException("Variable non déclarée : " + nom);
        }
        Type type = v.type;
        while (type instanceof ArrayType) {
            type = ((ArrayType) type).getTabType();
            profondeur++;
        }

        int num = J;
        J++;
        int reg = v.reg;
        int[] restant = new int[profondeur]; // éléments encore à afficher
        int[] adr = new int[profondeur]; // adresse de l'élément
        int[] resteBloc = new int[profondeur]; // cases restantes dans le bloc

        for (int d = 0; d < profondeur; d++) {
            restant[d] = nbRegistres++;
            adr[d] = nbRegistres++;
            resteBloc[d] = nbRegistres++;
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, '['));
            prog.addInstruction(new IO(IO.Op.OUT, R1));

            prog.addInstruction(new Mem(Mem.Op.LD, restant[d], reg));
            prog.addInstruction(new UALi(UALi.Op.ADD, adr[d], reg, 1));
            prog.addInstruction(new UAL(UAL.Op.XOR, resteBloc[d], resteBloc[d], resteBloc[d]));
            prog.addInstruction(new UALi(UALi.Op.ADD, resteBloc[d], resteBloc[d], TAILLE_BLOC));
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new CondJump(CondJump.Op.JEQU, restant[d], R1, "PRINT_FIN" + num + "_" + d)); // tableau
                                                                                                              // vide

            prog.addInstruction(new UAL("PRINT" + num + "_" + d, UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new CondJump(CondJump.Op.JNEQ, resteBloc[d], R1, "PRINT_BLOC" + num + "_" + d));
            prog.addInstruction(new Mem(Mem.Op.LD, adr[d], adr[d]));
            prog.addInstruction(new UALi(UALi.Op.ADD, resteBloc[d], resteBloc[d], TAILLE_BLOC));

            reg = nbRegistres++;
            prog.addInstruction(new Mem("PRINT_BLOC" + num + "_" + d, Mem.Op.LD, reg, adr[d]));
        }

        prog.addInstruction(new IO(IO.Op.PRINT, reg));

        for (int d = profondeur - 1; d >= 0; d--) {
            prog.addInstruction(new UALi(UALi.Op.ADD, adr[d], adr[d], 1));
            prog.addInstruction(new UALi(UALi.Op.SUB, resteBloc[d], resteBloc[d], 1));
            prog.addInstruction(new UALi(UALi.Op.SUB, restant[d], restant[d], 1));
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new CondJump(CondJump.Op.JEQU, restant[d], R1, "PRINT_FIN" + num + "_" + d));
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, ','));
            prog.addInstruction(new IO(IO.Op.OUT, R1));
            prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, ' '));
            prog.addInstruction(new IO(IO.Op.OUT, R1));
            prog.addInstruction(new JumpCall(JumpCall.Op.JMP, "PRINT" + num + "_" + d));

            prog.addInstruction(new UAL("PRINT_FIN" + num + "_" + d, UAL.Op.XOR, R1, R1, R1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, ']'));
            prog.addInstruction(new IO(IO.Op.OUT, R1));
        }

        prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, '\n'));
        prog.addInstruction(new IO(IO.Op.OUT, R1));
        return prog;
    }

    @Override
    public Program visitAssignment(grammarTCLParser.AssignmentContext ctx) {
        Program prog = new Program();
        // on cherche la variable, du bloc le plus interne au plus externe
        String nom = ctx.VAR().getText();
        Variable v = null;
        for (Map<String, Variable> bloc : blocs) {
            if (v == null) {
                v = bloc.get(nom);
            }
        }
        if (v == null) {
            throw new RuntimeException("Variable non déclarée : " + nom);
        }

        int nbIndices = ctx.expr().size() - 1;
        for (int i = 0; i <= nbIndices; i++) {
            prog.addInstructions(visit(ctx.expr(i)));
        }

        if (nbIndices == 0) {
            prog.addInstruction(new Mem(Mem.Op.LD, v.reg, SP));
            prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
            return prog;
        }

        int valeur = nbRegistres++;
        prog.addInstruction(new Mem(Mem.Op.LD, valeur, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        int[] indices = new int[nbIndices];
        for (int i = nbIndices - 1; i >= 0; i--) {
            indices[i] = nbRegistres++;
            prog.addInstruction(new Mem(Mem.Op.LD, indices[i], SP));
            prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        }

        int tab = v.reg;
        for (int i = 0; i < nbIndices; i++) {
            int num = J;
            J++;
            int adr = nbRegistres++;

            prog.addInstruction(new Mem(Mem.Op.LD, R1, tab));
            prog.addInstruction(new CondJump(CondJump.Op.JINF, indices[i], R1, "ASSEZ_LONG" + num));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, indices[i], 1));
            prog.addInstruction(new Mem(Mem.Op.ST, R1, tab));

            prog.addInstruction(new UALi("ASSEZ_LONG" + num, UALi.Op.ADD, adr, tab, 1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R2, indices[i], 0));

            // tant que R2 >= 20, on passe au bloc suivant
            prog.addInstruction(new UAL("BLOC" + num, UAL.Op.XOR, 3, 3, 3));
            prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, TAILLE_BLOC));
            prog.addInstruction(new CondJump(CondJump.Op.JINF, R2, 3, "BLOC_FIN" + num));
            prog.addInstruction(new UALi(UALi.Op.SUB, R2, R2, TAILLE_BLOC));
            prog.addInstruction(new UALi(UALi.Op.ADD, R1, adr, TAILLE_BLOC));
            prog.addInstruction(new Mem(Mem.Op.LD, adr, R1));
            prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
            prog.addInstruction(new CondJump(CondJump.Op.JNEQ, adr, 3, "BLOC" + num));

            prog.addInstruction(new UALi(UALi.Op.ADD, adr, TP, 0));
            prog.addInstruction(new Mem(Mem.Op.ST, adr, R1));
            for (int k = 0; k < TAILLE_BLOC + 1; k++) {
                prog.addInstruction(new Mem(Mem.Op.ST, 3, TP));
                prog.addInstruction(new UALi(UALi.Op.ADD, TP, TP, 1));
            }
            prog.addInstruction(new JumpCall(JumpCall.Op.JMP, "BLOC" + num));

            prog.addInstruction(new UAL("BLOC_FIN" + num, UAL.Op.ADD, adr, adr, R2));

            if (i == nbIndices - 1) {
                prog.addInstruction(new Mem(Mem.Op.ST, valeur, adr));
            } else {
                tab = nbRegistres++;
                prog.addInstruction(new Mem(Mem.Op.LD, tab, adr));
                prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
                prog.addInstruction(new CondJump(CondJump.Op.JNEQ, tab, R1, "SOUS_TAB" + num));
                prog.addInstruction(new UALi(UALi.Op.ADD, tab, TP, 0));
                prog.addInstruction(new Mem(Mem.Op.ST, tab, adr));
                for (int k = 0; k < TAILLE_BLOC + 2; k++) {
                    prog.addInstruction(new Mem(Mem.Op.ST, R1, TP));
                    prog.addInstruction(new UALi(UALi.Op.ADD, TP, TP, 1));
                }
                prog.addInstruction(new UALi("SOUS_TAB" + num, UALi.Op.ADD, SP, SP, 0));
            }
        }
        return prog;
    }

    @Override
    public Program visitBlock(grammarTCLParser.BlockContext ctx) {
        Program prog = new Program();
        blocs.push(new HashMap<>());
        for (int i = 0; i < ctx.instr().size(); i++) {
            prog.addInstructions(visit(ctx.instr(i)));
        }
        blocs.pop();
        return prog;
    }

    // FIN ADEM



    //DEBUT EOLE

      
        @Override
    public Program visitIf(grammarTCLParser.IfContext ctx) {

        Program prog = new Program();
        String labelElse = "ELSE_" + ctx.start.getTokenIndex();
        String labelEnd = "ENDIF_" + ctx.start.getTokenIndex();

        prog.addInstructions(visit(ctx.expr()));
        int valeur = nbRegistres;
        nbRegistres++;
        prog.addInstruction(new Mem(Mem.Op.LD, valeur, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new UAL(UAL.Op.XOR,nbRegistres,nbRegistres,nbRegistres));
        prog.addInstruction(new CondJump(CondJump.Op.JEQU, valeur, nbRegistres-1, labelElse));
        nbRegistres = nbRegistres+1;
        prog.addInstructions(visit(ctx.instr(0)));

        if (ctx.instr().size() > 1) {
            prog.addInstruction(new JumpCall(JumpCall.Op.JMP, labelEnd));
            prog.addInstruction(new UAL(labelElse,UAL.Op.XOR,nbRegistres, nbRegistres,nbRegistres));
            prog.addInstructions(visit(ctx.instr(1)));
        }

        prog.addInstruction(new UAL(labelEnd, UAL.Op.XOR, nbRegistres, nbRegistres, nbRegistres));
        return prog;
    }


    @Override
    public Program visitWhile(grammarTCLParser.WhileContext ctx) {
        Program prog = new Program();
        String labelEnd = "ENDWHILE_" + ctx.start.getTokenIndex();
        String labelstart = "STARTWHILE_" + ctx.start.getTokenIndex();
        prog.addInstruction(new UAL(labelstart, UAL.Op.XOR, nbRegistres, nbRegistres, nbRegistres));
        prog.addInstructions(visit(ctx.expr()));
        int valeur = nbRegistres;
        nbRegistres++;
        prog.addInstruction(new Mem(Mem.Op.LD, valeur, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new UAL(UAL.Op.XOR,nbRegistres,nbRegistres,nbRegistres));
        prog.addInstruction(new CondJump(CondJump.Op.JEQU, valeur, nbRegistres-1, labelEnd));
        nbRegistres= nbRegistres+1;
        prog.addInstructions(visit(ctx.instr()));
        prog.addInstruction(new JumpCall(JumpCall.Op.JMP,labelstart));
        prog.addInstruction(new UAL(labelEnd, UAL.Op.XOR, nbRegistres, nbRegistres, nbRegistres));
        return prog;
    }

    @Override
    public Program visitFor(grammarTCLParser.ForContext ctx) {
        Program prog = new Program();
        String labelEnd = "ENDFOR_" + ctx.start.getTokenIndex();
        String labelstart = "STARTFOR_" + ctx.start.getTokenIndex();
        prog.addInstructions(visit(ctx.instr(0)));
        prog.addInstructions(visit(ctx.expr()));
        int valeur = nbRegistres;
        nbRegistres++;
        prog.addInstruction(new Mem(Mem.Op.LD, valeur, SP));
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new UAL(UAL.Op.XOR,nbRegistres,nbRegistres,nbRegistres));
        prog.addInstruction(new CondJump(CondJump.Op.JEQU, valeur, nbRegistres-1, labelEnd));
        nbRegistres=nbRegistres+1;
        prog.addInstructions(visit(ctx.instr(2)));
        prog.addInstructions(visit(ctx.instr(1)));
        prog.addInstruction(new JumpCall(JumpCall.Op.JMP, labelstart));
        prog.addInstruction(new UAL(labelEnd, UAL.Op.XOR, nbRegistres, nbRegistres, nbRegistres));
        
        return prog;
    }

    @Override
    public Program visitReturn(grammarTCLParser.ReturnContext ctx) {
        Program prog = new Program();
        prog.addInstructions(visit(ctx.expr()));
        prog.addInstruction(new Mem(Mem.Op.ST,nbRegistres,0));
        prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
        prog.addInstruction(new Ret());
        return prog;
    }

    @Override
    public Program visitCore_fct(grammarTCLParser.Core_fctContext ctx) {
        Program prog = new Program();
        int i = 0;
        while (ctx.instr().size()>i){
            prog.addInstructions(visit(ctx.instr(i)));
            i++;
        }
        prog.addInstructions(visit(ctx.expr()));
        return prog;
    }

    @Override
    public Program visitDecl_fct(grammarTCLParser.Decl_fctContext ctx) {
        Program prog = new Program();
        int i = 1;
        prog.addInstructions(visit(ctx.type(0)));
        prog.addInstruction(new UAL(ctx.VAR(0).getText(), UAL.Op.XOR, nbRegistres, nbRegistres, nbRegistres));
        while (ctx.VAR().size()>i){
            String nom2 = ctx.VAR(i).getText();
            if (blocs.peek().containsKey(nom2)) {
                throw new RuntimeException("Variable déjà déclarée dans ce bloc : " + nom2);
            }
            Variable v2 = new Variable();
            v2.reg = nbRegistres++;
            v2.type = types.get(new UnknownType(ctx.VAR(i)));
            if (v2.type == null) {
                throw new RuntimeException("Type inconnu pour la variable : " + nom2);
            }
            blocs.peek().put(nom2, v2);
            prog.addInstruction(new Mem(Mem.Op.LD, v2.reg, 0));
            prog.addInstruction(new UALi(UALi.Op.SUB, 0, 0, 1));
            i++;
        }
        prog.addInstructions(visit(ctx.core_fct()));
        return prog;
    }

    @Override
    public Program visitMain(grammarTCLParser.MainContext ctx) {
        Program prog = new Program();
        int i = 0;
        while (ctx.decl_fct().size()>i){
            prog.addInstructions(visit(ctx.decl_fct(i)));
            i++;
        }
        prog.addInstructions(visit(ctx.core_fct()));
        return prog;
    }

}


//RESTE DES CHOSES A MODIFIER PARTIE EOLE

//FIN EOLE