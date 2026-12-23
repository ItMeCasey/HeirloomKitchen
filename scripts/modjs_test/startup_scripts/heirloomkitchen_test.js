// A startup script's listener has to live through /reload, and a server script's must not stack.
global.startupEaten = 0;
HeirloomKitchen.on('dishEaten', event => { global.startupEaten++; });
