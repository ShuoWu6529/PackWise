import { ApiClient } from "./api-client.js";
import { PackWiseGUI } from "./packwise-gui.js";

// The page is one PackWiseGUI object that talks to the server through an ApiClient object.
const gui = new PackWiseGUI(new ApiClient());
gui.start();
