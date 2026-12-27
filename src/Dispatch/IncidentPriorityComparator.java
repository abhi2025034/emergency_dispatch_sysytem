package Dispatch;

import Incidents.Incident;

import java.util.Comparator;

public class IncidentPriorityComparator implements Comparator<Incident> {

    @Override
    public int compare(Incident a, Incident b) {

        // b before a  ->  descending priority
        int byPriority = Double.compare(
                b.getPriorityWeight(),
                a.getPriorityWeight());

        if (byPriority != 0) {
            return byPriority;
        }

        // a before b  ->  ascending distance
        int byDistance = Double.compare(
                a.getDistanceFromBase(),
                b.getDistanceFromBase());

        if (byDistance != 0) {
            return byDistance;
        }

        return a.getId().compareTo(b.getId());
    }
}