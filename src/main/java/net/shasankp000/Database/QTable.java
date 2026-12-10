package net.shasankp000.Database;

import net.shasankp000.GameAI.State;
import net.shasankp000.GameAI.StateActions;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class QTable implements Serializable {
    private Map<StateActionPair, QEntry> qTable;

    public QTable() {
        this.qTable = new ConcurrentHashMap<>();
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (this.qTable == null) {
            this.qTable = new ConcurrentHashMap<>();
        } else if (!(this.qTable instanceof ConcurrentHashMap)) {
            this.qTable = new ConcurrentHashMap<>(this.qTable);
        }
    }

    public void addEntry(State state, StateActions.Action action, double qValue, State nextState) {
        StateActionPair pair = new StateActionPair(state, action);
        qTable.put(pair, new QEntry(qValue, nextState));
    }

    public QEntry getEntry(StateActionPair pair) {
        return qTable.get(pair);
    }

    public Map<StateActionPair, QEntry> getTable() {
        return qTable;
    }
}

