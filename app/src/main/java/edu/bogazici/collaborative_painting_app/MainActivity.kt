package edu.bogazici.collaborative_painting_app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import edu.bogazici.collaborative_painting_app.ui.theme.CollaborativePaintingAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Factory for creating [PaintingViewModel] instances.
 * This factory allows us to pass dependencies (like the `sendMessage` lambda)
 * to the ViewModel's constructor.
 *
 * @param sendMessage A lambda function used to send [Message] objects over the network.
 */
class PaintingViewModelFactory(private val sendMessage: (Message) -> Unit) : ViewModelProvider.Factory {
    /**
     * Creates a new instance of the given [modelClass].
     *
     * @param modelClass The class of the ViewModel to create.
     * @return A new ViewModel instance.
     * @throws IllegalArgumentException if the `modelClass` is not assignable from [PaintingViewModel].
     */
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PaintingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PaintingViewModel(sendMessage) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/**
 * The main activity for the Collaborative Painting App.
 * This activity sets up the UI, initializes the TCP client, and manages the lifecycle
 * of the network connection and the [PaintingViewModel].
 * It also implements [TcpClient.MessageListener] to receive messages from the server.
 */
class MainActivity : ComponentActivity(), TcpClient.MessageListener {

    private lateinit var tcpClient: TcpClient
    private val serverIp = "192.168.4.79" // IP address of the server
    private val serverPort = 5000 // Port number for the server

    /**
     * The [PaintingViewModel] instance for managing the painting state.
     * It's initialized using a factory to inject the `sendMessage` function.
     */
    private val paintingViewModel: PaintingViewModel by viewModels {
        PaintingViewModelFactory(tcpClient::sendMessage)
    }

    /**
     * Called when the activity is first created.
     * Initializes the [TcpClient] and sets up the Compose UI.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in [onSaveInstanceState].
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize the TCP client. It will connect in onStart().
        tcpClient = TcpClient(serverIp, serverPort, this)

        setContent {
            CollaborativePaintingAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PaintingScreen(viewModel = paintingViewModel)
                }
            }
        }
    }

    /**
     * Called when the activity is becoming visible to the user.
     * Initiates the connection to the TCP server on a background thread.
     */
    override fun onStart() {
        super.onStart()
        lifecycleScope.launch(Dispatchers.IO) {
            tcpClient.connect()
        }
    }

    /**
     * Called when the activity is no longer visible to the user.
     * Disconnects from the TCP server on a background thread.
     */
    override fun onStop() {
        super.onStop()
        lifecycleScope.launch(Dispatchers.IO) {
            tcpClient.disconnect()
        }
    }

    /**
     * Callback method for receiving messages from the [TcpClient].
     * Processes the received message on the main thread to update the UI via the ViewModel.
     *
     * @param message The [Message] object received from the server.
     */
    override fun onMessageReceived(message: Message) {
        lifecycleScope.launch(Dispatchers.Main) {
            Log.d("MainActivity", "Received message: ${message.content}")
            paintingViewModel.processNetworkMessage(message)
        }
    }
}