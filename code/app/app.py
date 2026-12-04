import sys
import urllib.error
import urllib.request

from PySide6.QtCore import QThread, Signal
from PySide6.QtWidgets import (
    QApplication,
    QLabel,
    QLineEdit,
    QPushButton,
    QVBoxLayout,
    QWidget,
)

class HomeWindow(QWidget):
    def __init__(self, username, on_logout):
        super().__init__()

        self.on_logout = on_logout

        self.setWindowTitle("Bookstore")
        self.setMinimumSize(500, 300)

        welcome_label = QLabel(f"Welcome, {username}!")
        welcome_label.setStyleSheet("font-size: 20px; font-weight: bold;")

        placeholder_label = QLabel(
            "Book search and ordering will go here."
        )

        logout_button = QPushButton("Log Out")
        logout_button.clicked.connect(self.logout)

        layout = QVBoxLayout()
        layout.addWidget(welcome_label)
        layout.addWidget(placeholder_label)
        layout.addStretch()
        layout.addWidget(logout_button)

        self.setLayout(layout)

    def logout(self):
        # Show the login window before closing this one.
        self.on_logout()
        self.close()


class LoginWorker(QThread):
    """
    Sends the login request in the background so the window stays responsive.
    """

    # The worker uses this signal to send the result back to the window.
    login_result = Signal(bool, str)

    def __init__(self, username, password):
        super().__init__()
        self.username = username
        self.password = password

    def run(self):
        # This matches the temporary format expected by our Java server.
        credentials = f"{self.username}:{self.password}"

        request = urllib.request.Request(
            url="http://localhost:8080/login",
            data=credentials.encode("utf-8"),
            method="POST",
        )

        try:
            with urllib.request.urlopen(request, timeout=5) as response:
                message = response.read().decode("utf-8")
                self.login_result.emit(True, message)

        except urllib.error.HTTPError as error:
            if error.code == 401:
                self.login_result.emit(False, "Invalid username or password.")
            else:
                self.login_result.emit(
                    False,
                    f"Server returned an error: {error.code}",
                )

        except urllib.error.URLError:
            self.login_result.emit(
                False,
                "Could not connect to the server. Is it running?",
            )

        except TimeoutError:
            self.login_result.emit(False, "The server took too long to respond.")


class LoginWindow(QWidget):
    def __init__(self):
        super().__init__()

        self.setWindowTitle("Bookstore Login")
        self.setMinimumWidth(350)

        self.title = QLabel("Welcome to the Bookstore")
        self.title.setStyleSheet("font-size: 20px; font-weight: bold;")

        self.username_input = QLineEdit()
        self.username_input.setPlaceholderText("Username")

        self.password_input = QLineEdit()
        self.password_input.setPlaceholderText("Password")

        # Hide the password as the user types.
        self.password_input.setEchoMode(QLineEdit.EchoMode.Password)

        self.login_button = QPushButton("Log In")
        self.login_button.clicked.connect(self.login)

        # Pressing Enter in the password field also starts login.
        self.password_input.returnPressed.connect(self.login)

        self.status_label = QLabel("")
        self.status_label.setWordWrap(True)

        layout = QVBoxLayout()
        layout.addWidget(self.title)
        layout.addWidget(self.username_input)
        layout.addWidget(self.password_input)
        layout.addWidget(self.login_button)
        layout.addWidget(self.status_label)

        self.setLayout(layout)

        # Keep a reference to the worker while it runs.
        self.login_worker = None

    def login(self):
        username = self.username_input.text().strip()
        password = self.password_input.text()

        if not username or not password:
            self.status_label.setText("Enter your username and password.")
            return

        # Our temporary server format uses a colon to separate the fields.
        if ":" in username:
            self.status_label.setText("Username cannot contain a colon yet.")
            return

        self.status_label.setText("Logging in...")
        self.login_button.setEnabled(False)

        self.login_worker = LoginWorker(username, password)
        self.login_worker.login_result.connect(self.show_login_result)
        self.login_worker.finished.connect(
            lambda: self.login_button.setEnabled(True)
        )
        self.login_worker.start()

    def show_login_result(self, success, message):
        if success:
            username = self.username_input.text().strip()

            self.password_input.clear()
            self.status_label.clear()

            # Keep a reference so the home window stays open.
            self.home_window = HomeWindow(username, self.show_login)

            self.home_window.show()
            self.hide()
        else:
            self.status_label.setText(message)

    def show_login(self):
        self.status_label.setText("You have been logged out.")
        self.show()


if __name__ == "__main__":
    app = QApplication(sys.argv)

    window = LoginWindow()
    window.show()

    sys.exit(app.exec())