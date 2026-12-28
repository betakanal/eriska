"""Exercise terminal startup without loading platform-specific termios."""
import runpy
import struct
import unittest
from pathlib import Path
from unittest.mock import Mock, patch

RELAY = str(Path(__file__).parent / "app/assets/console.py")


class ConsoleTest(unittest.TestCase):
    def run_relay(self, pid):
        self.io = Mock()
        self.io.forkpty.return_value = (pid, 7)
        self.io.write.return_value = 3
        self.io.select.return_value = ([0], [], [])
        self.io.read.side_effect = [b"R80 ", b"24\nDYWJj\n", b""]
        with patch.dict("sys.modules", {
            "termios": None, "tty": None, "pty": None,
            "fcntl": self.io, "os": self.io, "select": self.io,
        }):
            runpy.run_path(RELAY)

    def test_resize_and_input(self):
        self.run_relay(123)
        self.io.ioctl.assert_called_once_with(7, 0x5414, struct.pack("HHHH", 24, 80, 0, 0))
        self.io.write.assert_called_once_with(7, b"abc")
        self.io.close.assert_called_once_with(7)

    def test_bash(self):
        self.io = Mock()
        self.io.forkpty.return_value = (0, 7)
        self.io.execv.side_effect = SystemExit
        with patch.dict("sys.modules", {
            "termios": None, "tty": None, "pty": None,
            "fcntl": self.io, "os": self.io, "select": self.io,
        }), self.assertRaises(SystemExit):
            runpy.run_path(RELAY)
        self.io.execv.assert_called_once_with("/bin/bash", ["bash", "--norc", "--noprofile", "-i"])


if __name__ == "__main__":
    unittest.main()
