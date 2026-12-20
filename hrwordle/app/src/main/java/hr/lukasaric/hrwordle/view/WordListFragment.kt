package hr.lukasaric.hrwordle.view

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.databinding.FragmentWordListBinding
import hr.lukasaric.hrwordle.model.entity.Word
import kotlinx.coroutines.launch

class WordListFragment : Fragment(R.layout.fragment_word_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentWordListBinding.bind(view)
        val controller = (requireActivity() as MainActivity).wordController
        viewLifecycleOwner.lifecycleScope.launch {
            val search = controller.createWordSearch()
            binding.loading.visibility = View.GONE
            binding.words.emptyView = binding.empty

            fun showResults(query: String) {
                val matches = search.find(query)
                binding.words.adapter = ArrayAdapter(
                    requireContext(), R.layout.word_row, matches.map { it.rijec }
                )
                binding.words.setOnItemClickListener { _, _, position, _ ->
                    showDefinition(matches[position])
                }
            }

            showResults(binding.searchWords.text.toString())
            binding.searchWords.doAfterTextChanged { showResults(it.toString()) }
        }
    }

    private fun showDefinition(word: Word) {
        AlertDialog.Builder(requireContext())
            .setTitle(word.rijec)
            .setMessage(word.definicija)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
}
