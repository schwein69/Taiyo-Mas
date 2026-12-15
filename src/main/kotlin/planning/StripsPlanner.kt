package planning

import java.util.LinkedList
import java.util.Queue

/** Breadth-first STRIPS planner: returns a shortest plan, if one exists. */
class StripsPlanner {

    /**
     * Searches forward from the initial state, applying every action whose preconditions hold
     * (remove delete effects, then add add_effects) and skipping states already visited.
     *
     * @return the shortest action sequence reaching the goal (empty if already satisfied),
     *         or null if the goal is unreachable.
     */
    fun plan(problem: StripsProblem): List<StripsAction>? {
        val queue: Queue<Pair<Set<Proposition>, List<StripsAction>>> = LinkedList()
        val visited = mutableSetOf<Set<Proposition>>()

        queue.add(problem.initialState to emptyList())
        visited.add(problem.initialState)

        while (queue.isNotEmpty()) {
            val (currentState, currentPlan) = queue.poll()

            // Goal check
            if (currentState.containsAll(problem.goalState)) {
                return currentPlan
            }

            // Expand applicable actions
            for (action in problem.domain) {
                if (currentState.containsAll(action.preconditions)) {
                    val nextState = currentState.toMutableSet()
                    nextState.removeAll(action.deleteEffects)
                    nextState.addAll(action.addEffects)

                    if (!visited.contains(nextState)) {
                        visited.add(nextState)
                        queue.add(nextState to (currentPlan + listOf(action)))
                    }
                }
            }
        }
        return null
    }
}