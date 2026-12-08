// Week 9 practical: Kotlin domain model (start of A5)
// Invariant: 0 <= activeLoans <= limit, where limit is fixed for the account's lifetime.
// Rejection rule: a rejected operation returns false and leaves the state unchanged.

interface LoanPolicy { fun limit(): Int }

class StandardPolicy : LoanPolicy {
    override fun limit() = 3
}

class ResearchPolicy : LoanPolicy {
    override fun limit() = 5
}

class Account(private val policy: LoanPolicy) {
    // Read the limit once so it cannot change during the account's lifetime.
    private val limit: Int = policy.limit()

    var activeLoans: Int = 0
        private set   // clients can read, but only borrow()/returnOne() can change it

    init { require(limit >= 0) { "Policy limit must be non-negative" } }

    fun borrow(): Boolean {
        if (activeLoans >= limit) return false   // reject: state unchanged
        activeLoans++
        return true
    }

    fun returnOne(): Boolean {
        if (activeLoans == 0) return false       // reject: no loan exists
        activeLoans--
        return true
    }
}

// Boundary tests, run against any policy (interface dispatch).
fun exercise(policy: LoanPolicy, name: String) {
    val account = Account(policy)
    val limit = policy.limit()

    // 1. Empty return is rejected and state is unchanged.
    check(!account.returnOne()) { "$name: empty return should be rejected" }
    check(account.activeLoans == 0)

    // 2. Borrowing up to the exact limit is accepted.
    repeat(limit) { i ->
        check(account.borrow()) { "$name: borrow ${i + 1} should be accepted" }
    }
    check(account.activeLoans == limit)

    // 3. One extra borrow is rejected and state is unchanged.
    check(!account.borrow()) { "$name: borrow past limit should be rejected" }
    check(account.activeLoans == limit)

    // 4. Return everything, then a repeated return is rejected.
    repeat(limit) { check(account.returnOne()) }
    check(account.activeLoans == 0)
    check(!account.returnOne()) { "$name: repeated return should be rejected" }
    check(account.activeLoans == 0)

    println("$name (limit $limit): all boundary checks passed")
}

// Extension: pure state-transition version (no mutation, returns a new state).
data class LoanState(val activeLoans: Int, val limit: Int)

fun borrowPure(s: LoanState): Pair<LoanState, Boolean> =
    if (s.activeLoans >= s.limit) s to false else s.copy(activeLoans = s.activeLoans + 1) to true

fun returnPure(s: LoanState): Pair<LoanState, Boolean> =
    if (s.activeLoans == 0) s to false else s.copy(activeLoans = s.activeLoans - 1) to true

fun main() {
    // Interchangeable policies through the same LoanPolicy contract.
    exercise(StandardPolicy(), "StandardPolicy")
    exercise(ResearchPolicy(), "ResearchPolicy")

    // val does not freeze a mutable object: the reference is fixed, the object is not.
    val account = Account(StandardPolicy())
    account.borrow()
    check(account.activeLoans == 1)
    // account = Account(ResearchPolicy())   // would not compile: val cannot be reassigned
    val names = mutableListOf("a")
    names.add("b")
    check(names.size == 2)
    println("val demo: account.activeLoans=${account.activeLoans}, names=$names (contents changed through a val)")

    // Pure version: the old state is never modified.
    val start = LoanState(0, 1)
    val (afterBorrow, ok1) = borrowPure(start)
    val (afterExtra, ok2) = borrowPure(afterBorrow)
    check(ok1 && !ok2 && afterExtra == afterBorrow && start.activeLoans == 0)
    println("pure version: start=$start, afterBorrow=$afterBorrow, extra borrow accepted=$ok2")
}