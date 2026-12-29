package Type;
import java.util.HashMap;
import java.util.Map;


public  class PrimitiveType extends Type {
    private Type.Base type; 
    
    /**
     * Constructeur
     * @param type type de base
     */
    public PrimitiveType(Type.Base type) {
        this.type = type;
    }

    /**
     * Getter du type
     * @return type
     */
    public Type.Base getType() {
        return type;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        Map<UnknownType, Type> resultMap = new HashMap<UnknownType, Type>();
        if (this.equals(t)) { //pas de problème même types primitifs unifiables sans substitutions
            return resultMap;
        }
        if (t instanceof PrimitiveType) {//cas unification booléen et int impossible, on retourne null
            return null;
        }
        if (t instanceof UnknownType) { //cas unification type primitif avec type variable
            resultMap.put(((UnknownType) t), this);
            return resultMap;
        }//dans les deux autres cas l'unification est impossible, on renvoie donc null
        return null;
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'substitute'");
    }

    @Override
    public boolean contains(UnknownType v) {//un type primitif concret ne dépends jamais d'un type variable
        return false;
    }

    @Override
    public boolean equals(Object t) {
        if (t instanceof PrimitiveType) {
            return this.getType() == ((PrimitiveType) t).getType();
        }
        return false;
    }

    @Override
    public String toString() {
        return this.type.toString();
    }

}
