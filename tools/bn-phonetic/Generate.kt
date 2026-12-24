// writes app/src/main/assets/bn_phonetic.txt from the output of words.py
import helium314.keyboard.event.PhoneticDictionary
import java.io.File

fun main(args: Array<String>) {
    val lines = File(args[0]).readLines().map { it.split('\t') }
        .groupBy({ PhoneticDictionary.skeleton(it[0]) }, { it[0] + it[1] })
        .filterKeys { it.isNotEmpty() }
        .map { (skeleton, words) -> skeleton + "\t" + words.joinToString(" ") }
    // sort by UTF-8 bytes, same order as code points
    File(args[1]).writeText(lines.sorted().joinToString("\n") + "\n")
}
