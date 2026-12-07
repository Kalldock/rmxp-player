// Sendet echte Tastatur-Events an den X-Server (Test-Hilfe): xkey <Keysym> [Haltedauer ms]
#include <X11/Xlib.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>
extern int XTestFakeKeyEvent(Display*, unsigned int, Bool, unsigned long);
int main(int c, char **v) {
  if (c < 2) return 1;
  Display *d = XOpenDisplay(NULL); if (!d) return 2;
  int hold = c > 2 ? atoi(v[2]) : 120;
  KeySym ks = XStringToKeysym(v[1]); if (!ks) { fprintf(stderr, "bad keysym %s\n", v[1]); return 3; }
  KeyCode kc = XKeysymToKeycode(d, ks);
  XTestFakeKeyEvent(d, kc, True, 0); XFlush(d); usleep(hold * 1000);
  XTestFakeKeyEvent(d, kc, False, 0); XFlush(d); XCloseDisplay(d); return 0;
}
