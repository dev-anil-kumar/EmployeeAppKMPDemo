package com.example.simpleemployeemanagementapp.domain.algorithms

import com.example.simpleemployeemanagementapp.domain.model.Employee

class TopEarnersHeap {
    /**
     * Returns the top [count] employees by salary using a min-heap of size [count].
     * Time complexity: O(m log n), where m is total employees and n is requested top count.
     * Space complexity: O(n), because the heap holds at most [count] employees.
     *
     * A fixed-size min-heap avoids sorting the entire list. Full sorting costs O(m log m),
     * while this remains O(m log n), which is cheaper when n is small, such as top 5.
     */
    fun topNBySalary(employees: List<Employee>, count: Int = DEFAULT_TOP_COUNT): List<Employee> {
        val boundedCount = count.coerceIn(1, MAX_TOP_COUNT)
        val heap = MinSalaryHeap(boundedCount)
        employees.forEach { employee ->
            if (heap.size < boundedCount) {
                heap.add(employee)
            } else if (employee.salary > (heap.peek()?.salary ?: Double.NEGATIVE_INFINITY)) {
                heap.poll()
                heap.add(employee)
            }
        }
        return heap.toList().sortedByDescending { it.salary }
    }

    companion object {
        const val DEFAULT_TOP_COUNT = 5
        const val MAX_TOP_COUNT = 10
    }
}

private class MinSalaryHeap(private val capacity: Int) {
    private val values = mutableListOf<Employee>()
    val size: Int get() = values.size

    fun peek(): Employee? = values.firstOrNull()

    fun add(employee: Employee) {
        if (values.size == capacity) return
        values.add(employee)
        siftUp(values.lastIndex)
    }

    fun poll(): Employee? {
        if (values.isEmpty()) return null
        val root = values.first()
        val last = values.removeAt(values.lastIndex)
        if (values.isNotEmpty()) {
            values[0] = last
            siftDown(0)
        }
        return root
    }

    fun toList(): List<Employee> = values.toList()

    private fun siftUp(startIndex: Int) {
        var index = startIndex
        while (index > 0) {
            val parent = (index - 1) / 2
            if (values[parent].salary <= values[index].salary) break
            values.swap(parent, index)
            index = parent
        }
    }

    private fun siftDown(startIndex: Int) {
        var index = startIndex
        while (true) {
            val left = index * 2 + 1
            val right = left + 1
            var smallest = index
            if (left < values.size && values[left].salary < values[smallest].salary) smallest = left
            if (right < values.size && values[right].salary < values[smallest].salary) smallest = right
            if (smallest == index) break
            values.swap(index, smallest)
            index = smallest
        }
    }
}

private fun MutableList<Employee>.swap(first: Int, second: Int) {
    val temp = this[first]
    this[first] = this[second]
    this[second] = temp
}

