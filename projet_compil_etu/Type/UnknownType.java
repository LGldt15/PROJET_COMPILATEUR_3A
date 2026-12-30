package Type;
import java.util.HashMap;
import java.util.Map;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;

public class UnknownType extends Type {
    private String varName;
    private int varIndex;
    private static int newVariableCounter = 0;

    /**
     * Constructeur sans nom
     */
    public UnknownType(){
        this.varIndex = newVariableCounter++;
        this.varName = "#";
    }

    /**
     * Constructeur à partir d'un nom de variable et un numéro
     * @param s nom de variable
     * @param n numéro de la variable
     */
    public UnknownType(String s, int n)  {
        this.varName = s;        
        this.varIndex = n;
    }

    /**
     * Constructeur à partir d'un ParseTree (standardisation du nom de variable)
     * @param ctx ParseTree
     */
    public UnknownType(ParseTree ctx) {
        this.varName = ctx.getText();
        if (ctx instanceof TerminalNode) {
            this.varIndex = ((TerminalNode)ctx).getSymbol().getStartIndex();
        } else {
            if (ctx instanceof ParserRuleContext) {
                this.varIndex = ((ParserRuleContext)ctx).getStart().getStartIndex();
            }
            else {
                throw new Error("Illegal UnknownType construction");
            }
        }
    }

    /**
     * Getter du nom de variable de type
     * @return variable de type
     */
    public String getVarName() {
        return varName;
    }

    /**
     * Getter du numéro de variable de type
     * @return numéro de variable de type
     */
    public int getVarIndex() {
        return varIndex;
    }

    /**
     * Setter du numéro de variable de type
     * @param n numéro de variable de type
     */
    public void setVarIndex(int n) {
        this.varIndex = n;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        Map<UnknownType, Type> resultMap = new HashMap<UnknownType, Type>();
        if (t instanceof PrimitiveType) { //unification est symmétrique donc on réutilise le code
            return ((PrimitiveType) t).unify(this);
        }
        if (t instanceof UnknownType) { //cas de deux types inconnus, tout le temps unifiables
            resultMap.put(this,((UnknownType) t));
            return resultMap;
        }
        if (t instanceof ArrayType || t instanceof FunctionType) { //unifiable seulement si t ne dépends pas de this
            if (t.contains(this)) {
                return null;
            }
            resultMap.put(this, t);
            return resultMap;
        }
        return null; //cette ligne de code ne devrait jamais s'exécuter
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'substitute'");
    }

    @Override
    public boolean contains(UnknownType v) { //un type variable ne dépends de rien
        return false;
    }

    @Override
    public boolean equals(Object t) {
        if (t instanceof UnknownType) {
            if (varName == ((UnknownType)t).varName && varIndex == ((UnknownType)t).varIndex) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        String result = "Type variable ";
        result += this.varName;
        result += this.varIndex;
        return result;
    }

    

}
