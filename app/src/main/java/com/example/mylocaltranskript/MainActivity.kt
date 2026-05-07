package com.example.mylocaltranskript

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var textViewEmptyState: TextView
    private lateinit var adapter: ItemAdapter
    private lateinit var btnRecord: Button
    private lateinit var btnClear: Button
    private lateinit var tabLayout: TabLayout
    private lateinit var speechRecognizer: SpeechRecognizer
    private var isListening = false
    
    private val viewModel: ListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        textViewEmptyState = findViewById(R.id.textViewEmptyState)
        btnRecord = findViewById(R.id.btnRecord)
        btnClear = findViewById(R.id.btnClear)
        tabLayout = findViewById(R.id.tabLayout)

        setupRecyclerView()
        setupSwipeToDelete()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tab?.text?.toString()?.let { viewModel.setCategory(it) }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Observe items from ViewModel
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.items.collect { items ->
                    adapter.updateData(items)
                    updateEmptyState(items.isEmpty())
                }
            }
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                btnRecord.text = "Höre zu..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { resetButtonState() }
            override fun onError(error: Int) {
                resetButtonState()
                val message = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Nichts erkannt"
                    else -> "Fehler: $error"
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    viewModel.insertItemsFromSpeech(matches[0])
                }
                resetButtonState()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        btnRecord.setOnClickListener {
            if (isListening) {
                speechRecognizer.stopListening()
                resetButtonState()
            } else {
                if (checkPermission()) {
                    speechRecognizer.startListening(speechIntent)
                    isListening = true
                    btnRecord.text = "Stopp"
                } else {
                    requestPermission()
                }
            }
        }

        btnClear.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Liste leeren")
                .setMessage("Möchtest du wirklich alle Einträge der Kategorie '${viewModel.currentCategory.value}' löschen?")
                .setPositiveButton("Löschen") { _, _ -> viewModel.clearCategory() }
                .setNegativeButton("Abbrechen", null)
                .show()
        }
    }

    private fun setupRecyclerView() {
        adapter = ItemAdapter(
            items = emptyList(),
            onDoneChanged = { updatedItem -> viewModel.updateItem(updatedItem) },
            onDeleteClicked = { itemToDelete -> viewModel.deleteItem(itemToDelete) },
            onItemClicked = { itemToEdit -> showEditDialog(itemToEdit) }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupSwipeToDelete() {
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                return false
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val itemToDelete = adapter.getItemAt(position)
                viewModel.deleteItem(itemToDelete)
                
                Snackbar.make(recyclerView, "Eintrag gelöscht", Snackbar.LENGTH_LONG)
                    .setAction("Rückgängig") {
                        // In einer echten App würde man hier das Item wieder einfügen
                        // Für dieses Beispiel lassen wir es beim Löschen
                    }.show()
            }
        }
        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerView)
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            recyclerView.visibility = View.GONE
            textViewEmptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            textViewEmptyState.visibility = View.GONE
        }
    }

    private fun showEditDialog(item: ListItem) {
        val editText = EditText(this)
        editText.setText(item.name)
        
        AlertDialog.Builder(this)
            .setTitle("Eintrag bearbeiten")
            .setView(editText)
            .setPositiveButton("Speichern") { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) {
                    viewModel.updateItem(item.copy(name = newName))
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun resetButtonState() {
        isListening = false
        btnRecord.text = "Aufnahme starten"
    }

    private fun checkPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermission() {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 100)
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer.destroy()
    }
}
