package hr.lukasaric.hrwordle.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.GridLayout
import android.widget.TextView
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.controller.CroatianTiles

class AlphabetView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : GridLayout(context, attrs) {
    private val labels = CroatianTiles.alphabet.associateWith { letter ->
        val label = LayoutInflater.from(context).inflate(R.layout.alphabet_letter, this, false) as TextView
        label.text = letter
        addView(label)
        label
    }

    fun showAbsentLetters(isAbsent: (String) -> Boolean) {
        labels.forEach { (letter, label) ->
            val absent = isAbsent(letter)
            label.paint.isStrikeThruText = absent
            label.alpha = if (absent) 0.5f else 1f
            label.invalidate()
        }
    }
}
