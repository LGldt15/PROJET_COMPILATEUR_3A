package Type;
import java.util.Map;

public class ArrayType extends Type{
    private Type tabType;
    
    /**
     * Constructeur
     * @param t type des éléments du tableau
     */
    public ArrayType(Type t) {
        this.tabType = t;
    }

    /**
     * Getter du type des éléments du tableau
     * @return type des éléments du tableau
     */
    public Type getTabType() {
       return tabType;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        if (t instanceof PrimitiveType || t instanceof UnknownType) { //unification symmétrique
            return t.unify(this);
        }
        if (t instanceof ArrayType) {
            return this.getTabType().unify(((ArrayType)t).getTabType());
        }
        if (t instanceof FunctionType) {//un tableau n'est jamais unifiable avec une fonction
            return null;
        }
        return null;//cette ligne de code ne evrait jamais s'exécuter mais est nécessaire à la compilation de ArrayType
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'substitute'");
    }

    @Override
    public boolean contains(UnknownType v) {
        if (tabType.equals(v)) {
            return true;
        }
        return tabType.contains(v);
    }

    public boolean equals(Object t) {
        if (t instanceof ArrayType) {
            return ((ArrayType)t).getTabType().equals(this.getTabType());
        }
        return false;
    }

    @Override
    public String toString() {
        return "Tableau de " + tabType.toString();
    }

    
}
