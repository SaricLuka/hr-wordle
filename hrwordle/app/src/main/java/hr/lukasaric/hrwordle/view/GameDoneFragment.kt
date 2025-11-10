package hr.lukasaric.hrwordle.view

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import hr.lukasaric.hrwordle.R

class GameDoneFragment : DialogFragment() {
    companion object {
        private const val ARG_TITLE = "dialog_title"
        private const val ARG_MESSAGE = "dialog_message"

        fun newInstance(title: String, message: String): GameDoneFragment {
            val fragment = GameDoneFragment()
            val args = Bundle()
            args.putString(ARG_TITLE, title)
            args.putString(ARG_MESSAGE, message)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val title = arguments?.getString(ARG_TITLE) ?: getString(R.string.victory)
        val message = arguments?.getString(ARG_MESSAGE) ?: getString(R.string.game_done_text)

        return AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.ok) { dialog, _ -> dialog.dismiss() }
            .create()
    }

}