package planning

/** A STRIPS planning problem: start state, goal and the actions the planner may use. */
data class StripsProblem(
    /** Propositions true at the start. */
    val initialState: Set<Proposition>,
    /** Propositions that must hold at the end. */
    val goalState: Set<Proposition>,
    /** Actions applicable to this problem. */
    val domain: Set<StripsAction>
)