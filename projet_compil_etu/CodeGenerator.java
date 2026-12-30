import java.util.Map;

import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;

import Asm.CondJump;
import Asm.JumpCall;
import Asm.Mem;
import Asm.Program;
import Asm.UAL;
import Asm.UALi;
import Type.Type;
import Type.UnknownType;

public class CodeGenerator  extends AbstractParseTreeVisitor<Program> implements grammarTCLVisitor<Program> {


    //constantes registre
    private static final int SP=0;
    private static final int R1=1;
    private static final int R2=2;
    private int J=0;
    private static final int TAILLE_BLOC = 20; //taille des intervalles de tableau 
    private static final int TP = 5; //prochaine case libre tableau p

    private Map<UnknownType,Type> types;

    /**
     * Constructeur
     * @param types types de chaque variable du code source
     */
    public CodeGenerator(Map<UnknownType, Type> types) {
        this.types = types;
    }

@Override
    public Program visitNegation(grammarTCLParser.NegationContext ctx) {
        Program prog=new Program();

        prog.addInstructions(visit(ctx.expr()));
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));
        prog.addInstruction(new UALi(UALi.Op.XOR,R1, R1, 1));//comm c'est un boolean il vaus 0 ou 1 donc XOR avec 1 l inverse
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }

    @Override
    public Program visitComparison(grammarTCLParser.ComparisonContext ctx) {
        
        Program prog=new Program();
        CondJump.Op op;
        switch (ctx.op.getText()) {
            case "<":
                op=CondJump.Op.JINF;
                break;
            case ">":
                op=CondJump.Op.JSUP;
                break;
            case "<=":
                op=CondJump.Op.JIEQ;
                break;
            case ">=":
                op=CondJump.Op.JSEQ;
                break;
            case "==":
                op=CondJump.Op.JEQU; //sert a rien ici ca appele par visitEquality()
                break;
            case "!=":
                op=CondJump.Op.JNEQ;//sert a rien ici ca appele par visitEquality()
                break;
        
            default:
                throw new UnsupportedOperationException("Not a valid comparisaon operator");
        }
        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD,R2,SP));
        prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, 1));
        prog.addInstruction(new CondJump(op,R1,R2,"JUMP"+Integer.toString(J)));

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new Mem(Mem.Op.ST, 3,SP));

        prog.addInstruction(new Mem("JUMP"+Integer.toString(J),Mem.Op.ST,3,SP));

        J++;
        return prog;
    }

    @Override
    public Program visitOr(grammarTCLParser.OrContext ctx) {
        Program prog=new Program();

        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));
        prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));
        prog.addInstruction(new Mem(Mem.Op.LD,R2,SP));
        prog.addInstruction(new UAL(UAL.Op.OR,R1, R1, R2));//comm c'est un boolean il vaus 0 ou 1 donc XOR avec 1 l inverse
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));

        return prog;
    }

    @Override
    public Program visitOpposite(grammarTCLParser.OppositeContext ctx) {
        Program prog=new Program();

        prog.addInstructions(visit(ctx.expr()));
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));
        prog.addInstruction(new UAL(UAL.Op.XOR, R2, R2, R2));
        prog.addInstruction(new UAL(UAL.Op.SUB,R2,R2,R1));
        prog.addInstruction(new Mem(Mem.Op.ST,R2,SP));
        return prog;
    }

    @Override
    public Program visitInteger(grammarTCLParser.IntegerContext ctx) {        
        Program prog = new Program();
        prog.addInstruction(new UALi(UALi.Op.ADD,SP,SP,1));
        prog.addInstruction(new UAL(UAL.Op.XOR,R1,R1,R1));
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, Integer.parseInt(ctx.INT().getText())));
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));
        return prog;
    }


    @Override
    public Program visitTab_access(grammarTCLParser.Tab_accessContext ctx) {
        Program prog = new Program();
        prog.addInstructions(visit(ctx.expr(0)));               // empile p
        prog.addInstructions(visit(ctx.expr(1)));               // empile i

        String boucle = "TAB_LOOP" + J;
        String fin = "TAB_END" + J;
        J++;

        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP));        // R2 = i
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));        // R1 = p
        prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, 1));  // R1 = premier bloc

        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, TAILLE_BLOC)); // R3 = 10

        // si i < 10, on est dans le bon bloc
        prog.addInstruction(new CondJump(boucle, CondJump.Op.JINF, R2, 3, fin));
        prog.addInstruction(new UALi(UALi.Op.ADD, 4, R1, TAILLE_BLOC)); // case "suivant"
        prog.addInstruction(new Mem(Mem.Op.LD, R1, 4));         // bloc suivant
        prog.addInstruction(new UALi(UALi.Op.SUB, R2, R2, TAILLE_BLOC));
        prog.addInstruction(new JumpCall(JumpCall.Op.JMP, boucle));

        prog.addInstruction(new UAL(fin, UAL.Op.ADD, R1, R1, R2)); // adresse de t[i]
        prog.addInstruction(new Mem(Mem.Op.LD, R1, R1));        // R1 = t[i]
        prog.addInstruction(new Mem(Mem.Op.ST, R1, SP));        // au sommet de la pile
        return prog;
    }

    @Override
    public Program visitBrackets(grammarTCLParser.BracketsContext ctx) {
        return visit(ctx.expr());
    }


    //LINA


    @Override
    public Program visitCall(grammarTCLParser.CallContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitCall'");
    }

    @Override
    public Program visitBoolean(grammarTCLParser.BooleanContext ctx) {
        int val=0; //defaut false
        Program prog = new Program();
        prog.addInstruction(new UALi(UALi.Op.ADD,SP,SP,1));
        prog.addInstruction(new UAL(UAL.Op.XOR,R1,R1,R1));
        if(ctx.getText().equals("true")){
            val=1;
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
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));
        prog.addInstruction(new UAL(UAL.Op.XOR,R2,R2,R2));
        prog.addInstruction(new CondJump(CondJump.Op.JEQU, R1, R2, end));
        prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new UALi(end,UALi.Op.ADD,SP,SP,0));

        
        return prog;                   
    }

    @Override
    public Program visitVariable(grammarTCLParser.VariableContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitVariable'");
    }

    @Override
    
    public Program visitMultiplication(grammarTCLParser.MultiplicationContext ctx) {
        Program prog = new Program();
        String operateur = ctx.op.getText();

        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));

        prog.addInstruction(new Mem(Mem.Op.LD, R1, SP));          // R1 = droite 
        prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
        prog.addInstruction(new Mem(Mem.Op.LD, R2, SP));          // R2 = gauche 

        if (operateur.equals("*")) {
            prog.addInstruction(new UAL(UAL.Op.MUL, 3, R2, R1));
        } else {
            String fin = "DIV_END" + J;
            J++;
            //gestion de l arrondi si signes differents 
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
         
        Program prog=new Program();
        CondJump.Op op;
        switch (ctx.op.getText()) {
            case "==":
                op=CondJump.Op.JEQU; 
                break;
            case "!=":
                op=CondJump.Op.JNEQ;
                break;
        default:
            throw new UnsupportedOperationException("Unimplemented method 'visitEquality'");
        }
        prog.addInstructions(visit(ctx.expr(0)));
        prog.addInstructions(visit(ctx.expr(1)));
        prog.addInstruction(new Mem(Mem.Op.LD,R2,SP));
        prog.addInstruction(new UALi(UALi.Op.SUB,SP,SP,1));
        prog.addInstruction(new Mem(Mem.Op.LD,R1,SP));
        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new UALi(UALi.Op.ADD, 3, 3, 1));
        prog.addInstruction(new CondJump(op,R1,R2,"JUMP"+Integer.toString(J)));
        prog.addInstruction(new UAL(UAL.Op.XOR, 3, 3, 3));
        prog.addInstruction(new Mem("JUMP"+Integer.toString(J),Mem.Op.ST,3,SP));

        J++;

        return prog;
    }

    @Override
    public Program visitTab_initialization(grammarTCLParser.Tab_initializationContext ctx) {
        Program prog = new Program();
        int n = ctx.expr().size();
        for(int i =0; i<n; i++){
            prog.addInstructions(visit(ctx.expr(i)));
        }
        for (int k = n-1; k < n-1; k--) {
            prog.addInstruction(new Mem(Mem.Op.LD, R1, SP)); 
            prog.addInstruction(new UALi(UALi.Op.SUB, SP, SP, 1));
            prog.addInstruction(new UALi(UALi.Op.ADD, R2, TP, 1 + k));  
            prog.addInstruction(new Mem(Mem.Op.ST, R1, R2));

        }
    prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
    prog.addInstruction(new UALi(UALi.Op.ADD, R1, R1, n));
    prog.addInstruction(new Mem(Mem.Op.ST, R1, TP));

   
    prog.addInstruction(new UAL(UAL.Op.XOR, R1, R1, R1));
    prog.addInstruction(new UALi(UALi.Op.ADD, R2, TP, TAILLE_BLOC + 1));
    prog.addInstruction(new Mem(Mem.Op.ST, R1, R2));

    prog.addInstruction(new UALi(UALi.Op.ADD, SP, SP, 1));
    prog.addInstruction(new Mem(Mem.Op.ST, TP, SP));

    
    prog.addInstruction(new UALi(UALi.Op.ADD, TP, TP, TAILLE_BLOC + 2));

        return prog;
    }
//lina fin
    @Override
    public Program visitAddition(grammarTCLParser.AdditionContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitAddition'");
    }

    @Override
    public Program visitBase_type(grammarTCLParser.Base_typeContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBase_type'");
    }

    @Override
    public Program visitTab_type(grammarTCLParser.Tab_typeContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitTab_type'");
    }

    @Override
    public Program visitDeclaration(grammarTCLParser.DeclarationContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitDeclaration'");
    }

    @Override
    public Program visitPrint(grammarTCLParser.PrintContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitPrint'");
    }

    @Override
    public Program visitAssignment(grammarTCLParser.AssignmentContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitAssignment'");
    }

    @Override
    public Program visitBlock(grammarTCLParser.BlockContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBlock'");
    }

    @Override
    public Program visitIf(grammarTCLParser.IfContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitIf'");
    }

    @Override
    public Program visitWhile(grammarTCLParser.WhileContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitWhile'");
    }

    @Override
    public Program visitFor(grammarTCLParser.ForContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitFor'");
    }

    @Override
    public Program visitReturn(grammarTCLParser.ReturnContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitReturn'");
    }

    @Override
    public Program visitCore_fct(grammarTCLParser.Core_fctContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitCore_fct'");
    }

    @Override
    public Program visitDecl_fct(grammarTCLParser.Decl_fctContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitDecl_fct'");
    }

    @Override
    public Program visitMain(grammarTCLParser.MainContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitMain'");
    }

        
}
