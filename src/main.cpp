#include <SDL.h>
#include <algorithm>
#include <array>
#include <cctype>
#include <cstdio>
#include <string>
#include <vector>
#include <filesystem>
#include <sys/types.h>
#include <sys/wait.h>
#include <unistd.h>

// KNULLI Game Store native shell — v0.6 visual baseline.
// 640x480, SDL2 only, large D-pad-selectable controls.
struct Item { std::string name, sub; };
struct Game { std::string name, genre, year, availability, source, url, desc; };
static const std::vector<Item> platforms = {
 {"SCUMMVM","POINT-AND-CLICK ADVENTURES"},{"DOS","CLASSIC PC GAMES"},
 {"AMIGA","16-BIT HOME COMPUTER"},{"PORTS","NATIVE AND ENHANCED PORTS"},
 {"ARCADE","COIN-OP CLASSICS"},{"COMMODORE 64","8-BIT HOME COMPUTER"},{"SETTINGS","ACCOUNTS AND DISPLAY"},
 {"QUIT APP","EXIT TO KNULLI"}
};
static const std::vector<std::string> scummGenres = {
 "POINT-AND-CLICK","GRAPHIC ADVENTURE","MYSTERY & DETECTIVE","COMEDY ADVENTURE",
 "SCI-FI ADVENTURE","HORROR ADVENTURE","FANTASY ADVENTURE","PUZZLE ADVENTURE",
 "INTERACTIVE FICTION","NARRATIVE ADVENTURE","KIDS & FAMILY","EDUCATIONAL"
};
static const std::vector<Game> games = {
 {"BENEATH A STEEL SKY","SCI-FI ADVENTURE","1994","FREE","SCUMMVM OFFICIAL FREEWARE","https://www.scummvm.org/games/","Cyberpunk point-and-click adventure. Original game data is officially freeware."},
 {"FLIGHT OF THE AMAZON QUEEN","FANTASY ADVENTURE","1995","FREE","SCUMMVM OFFICIAL FREEWARE","https://www.scummvm.org/games/","Comic pulp adventure with jungle temples and inventory puzzles."},
 {"MANIAC MANSION","HORROR ADVENTURE","1987","OWN COPY","SCUMMVM COMPATIBILITY","https://www.scummvm.org/compatibility/","Bring compatible game data from a copy you own."},
 {"DAY OF THE TENTACLE","COMEDY ADVENTURE","1993","PAID / OWN COPY","GOG STORE LISTING","https://www.gog.com/en/games?query=Day%20of%20the%20Tentacle","Time-travel cartoon adventure. Check current edition and compatibility."},
 {"MONKEY ISLAND 2","COMEDY ADVENTURE","1991","PAID / OWN COPY","GOG STORE SEARCH","https://www.gog.com/en/games?query=Monkey%20Island%202","Guybrush Threepwood returns in a classic graphic adventure."},
 {"BROKEN SWORD","MYSTERY & DETECTIVE","1996","PAID / OWN COPY","GOG STORE SEARCH","https://www.gog.com/en/games?query=Broken%20Sword","A globe-spanning mystery adventure."},
 {"LURE OF THE TEMPTRESS","FANTASY ADVENTURE","1992","FREE","SCUMMVM OFFICIAL FREEWARE","https://www.scummvm.org/games/","Fantasy adventure from Revolution Software."},
 {"DREAMWEB","HORROR ADVENTURE","1994","FREE","SCUMMVM OFFICIAL FREEWARE","https://www.scummvm.org/games/","Dark cyberpunk adventure with a top-down perspective."}
};
struct Color { Uint8 r,g,b; };
static const Color BG{5,7,17}, NAVY{16,26,58}, PANEL{16,40,75}, PANEL2{23,65,107}, CYAN{84,247,255}, MINT{93,255,178}, WHITE{231,251,255}, MUTED{145,186,212}, PINK{255,79,216}, PURPLE{119,116,167};
SDL_Window* win=nullptr; SDL_Renderer* ren=nullptr; SDL_GameController* pad=nullptr;
int screen=0, selected=0, platform=0, genre=0, game=0, scroll=0; bool amiga=true, running=true; std::string notice="SELECT A PLATFORM";

bool initSdl(){
 if(SDL_Init(SDL_INIT_VIDEO|SDL_INIT_GAMECONTROLLER|SDL_INIT_EVENTS)!=0)return false;
 win=SDL_CreateWindow("RetroBox",SDL_WINDOWPOS_CENTERED,SDL_WINDOWPOS_CENTERED,640,480,SDL_WINDOW_FULLSCREEN_DESKTOP);
 if(!win)win=SDL_CreateWindow("RetroBox",SDL_WINDOWPOS_CENTERED,SDL_WINDOWPOS_CENTERED,640,480,SDL_WINDOW_SHOWN);
 if(!win)return false;
 ren=SDL_CreateRenderer(win,-1,SDL_RENDERER_ACCELERATED|SDL_RENDERER_PRESENTVSYNC);
 if(!ren)ren=SDL_CreateRenderer(win,-1,SDL_RENDERER_SOFTWARE);
 if(!ren)return false;
 SDL_RenderSetLogicalSize(ren,640,480);SDL_RenderSetIntegerScale(ren,SDL_TRUE);
 for(int i=0;i<SDL_NumJoysticks();i++)if(SDL_IsGameController(i)){pad=SDL_GameControllerOpen(i);if(pad)break;}
 return true;
}
void closeSdl(){
 if(pad){SDL_GameControllerClose(pad);pad=nullptr;}
 if(ren){SDL_DestroyRenderer(ren);ren=nullptr;}
 if(win){SDL_DestroyWindow(win);win=nullptr;}
 SDL_Quit();
}
std::string findRetsurfLauncher(){
 const char* configured=std::getenv("RETROBOX_RETSURF_LAUNCHER");
 if(configured&&*configured&&access(configured,X_OK)==0)return configured;
 char* base=SDL_GetBasePath();
 std::filesystem::path appDir=base?std::filesystem::path(base):std::filesystem::path();
 if(base)SDL_free(base);
 std::vector<std::filesystem::path> candidates;
 if(!appDir.empty())candidates.push_back(appDir.parent_path()/"Retsurf.sh");
 candidates.push_back("/roms/ports/Retsurf.sh");
 candidates.push_back("/roms/ports/retsurf.sh");
 for(const auto& p:candidates)if(access(p.c_str(),X_OK)==0)return p.string();
 return {};
}
void launchRetsurf(){
 const std::string launcher=findRetsurfLauncher();
 if(launcher.empty()){notice="RETSURF NOT FOUND - INSTALL THE PORTMASTER PACKAGE";return;}
 closeSdl();
 pid_t child=fork();
 if(child==0){execl("/bin/bash","bash",launcher.c_str(),(char*)nullptr);_exit(127);}
 if(child>0){int status=0;while(waitpid(child,&status,0)<0){}}
 if(!initSdl()){running=false;return;}
 notice="RETURNED FROM RETSURF";
}
// Compact 5x7 glyphs; deliberately limited to uppercase, digits and punctuation.
static const unsigned char font[][5] = {
{0,0,0,0,0},{0,0,95,0,0},{0,7,0,7,0},{20,127,20,127,20},{36,42,127,42,18},{35,19,8,100,98},{54,73,86,32,80},{0,5,3,0,0},{0,28,34,65,0},{0,65,34,28,0},{20,8,62,8,20},{8,8,62,8,8},{0,80,48,0,0},{8,8,8,8,8},{0,96,96,0,0},{32,16,8,4,2},
{62,81,73,69,62},{0,66,127,64,0},{66,97,81,73,70},{33,65,69,75,49},{24,20,18,127,16},{39,69,69,69,57},{60,74,73,73,48},{1,113,9,5,3},{54,73,73,73,54},{6,73,73,41,30},
{0,54,54,0,0},{0,86,54,0,0},{8,20,34,65,0},{20,20,20,20,20},{0,65,34,20,8},{2,1,81,9,6},{50,73,121,65,62},
{126,17,17,17,126},{127,73,73,73,54},{62,65,65,65,34},{127,65,65,34,28},{127,73,73,73,65},{127,9,9,9,1},{62,65,73,73,122},{127,8,8,8,127},{0,65,127,65,0},{32,64,65,63,1},{127,8,20,34,65},{127,64,64,64,64},{127,2,12,2,127},{127,4,8,16,127},{62,65,65,65,62},{127,9,9,9,6},{62,65,81,33,94},{127,9,25,41,70},{70,73,73,73,49},{1,1,127,1,1},{63,64,64,64,63},{31,32,64,32,31},{63,64,56,64,63},{99,20,8,20,99},{7,8,112,8,7},{97,81,73,69,67}
};
void color(Color c){SDL_SetRenderDrawColor(ren,c.r,c.g,c.b,255);} void rect(int x,int y,int w,int h,Color c){color(c);SDL_Rect r{x,y,w,h};SDL_RenderFillRect(ren,&r);} void outline(int x,int y,int w,int h,Color c,int t=3){rect(x,y,w,t,c);rect(x,y+h-t,w,t,c);rect(x,y,t,h,c);rect(x+w-t,y,t,h,c);}
int glyph(char c){if(c>='a'&&c<='z')c-=32;if(c>='0'&&c<='9')return 16+c-'0';if(c>='A'&&c<='Z')return 33+c-'A';switch(c){case ' ':return 0;case '!':return 1;case '"':return 2;case '#':return 3;case '$':return 4;case '%':return 5;case '&':return 6;case '\'':return 7;case '(':return 8;case ')':return 9;case '*':return 10;case '+':return 11;case ',':return 12;case '-':return 13;case '.':return 14;case '/':return 15;case ':':return 26;case ';':return 27;case '<':return 28;case '=':return 29;case '>':return 30;case '?':return 31;case '@':return 32;case '[':return 44;case ']':return 45;case '^':return 46;case '_':return 47;default:return 0;}}
void text(int x,int y,const std::string&s,int scale,Color c,int maxw=600){color(c);int ox=x;for(char ch:s){if(ch=='\n'){y+=9*scale;x=ox;continue;}if(x-ox>maxw-6*scale)break;int g=glyph(ch);for(int col=0;col<5;col++)for(int row=0;row<7;row++)if(font[g][col]&(1<<row)){SDL_Rect p{x+col*scale,y+row*scale,scale,scale};SDL_RenderFillRect(ren,&p);}x+=6*scale;}}
std::string clip(std::string s,int n){if((int)s.size()>n)return s.substr(0,n-3)+"...";return s;}
void button(int x,int y,int w,int h,const std::string&title,const std::string&sub,bool active){rect(x,y,w,h,active?PANEL2:PANEL);outline(x,y,w,h,active?CYAN:PURPLE,4);text(x+12,y+14,clip(title,23),2,WHITE,w-20);if(!sub.empty())text(x+12,y+h-23,clip(sub,34),1,MUTED,w-20);}
void header(const std::string&t,const std::string&sub){rect(0,0,640,55,{8,11,32});rect(0,52,640,3,amiga?PINK:CYAN);text(16,12,"KNULLI GAME STORE",2,amiga?PINK:CYAN);text(16,34,t,1,WHITE);text(400,17,amiga?"AMIGA NEON":"C64 NEON",1,MINT);text(16,65,sub,1,MUTED);}
void footer(){rect(0,446,640,34,{8,11,32});rect(0,446,640,2,amiga?PINK:CYAN);text(14,459,"D-PAD MOVE   B SELECT   A BACK",1,CYAN);text(500,459,"RETROBOX 0.7",1,MUTED);if(!notice.empty()&&notice!="SELECT A PLATFORM")text(14,434,clip(notice,94),1,MINT);}
std::vector<int> filteredGames(){
 std::vector<int> ids;
 for(int i=0;i<(int)games.size();i++){
  // All current ScummVM entries are point-and-click graphic adventures.
  if(genre<=1 || games[i].genre==scummGenres[genre]) ids.push_back(i);
 }
 return ids;
}
void draw(){
 rect(0,0,640,480,BG);
 if(screen==0){header("CHOOSE PLATFORM","PICK A SYSTEM TO BROWSE ITS GAMES");for(int i=0;i<8;i++){int x=14+(i%2)*306,y=88+(i/2)*85;button(x,y,294,76,platforms[i].name,platforms[i].sub,selected==i);}}
 else if(screen==1){header("CHOOSE GENRE",platforms[platform].name+" / SELECT A GENRE");for(int i=0;i<12;i++){int x=14+(i%2)*306,y=91+(i/2)*57;button(x,y,294,49,scummGenres[i],"",selected==i);}}
 else if(screen==2){
  header("AVAILABLE GAMES",platforms[platform].name+" / SELECT A GAME");int shown=0;auto ids=filteredGames();
  for(int pos=scroll;pos<(int)ids.size()&&shown<6;pos++){int idx=ids[pos],y=91+shown*56;button(14,y,612,49,games[idx].name,games[idx].year+"  /  "+games[idx].availability,selected==shown);shown++;}
  if(ids.size()>6)text(540,426,std::to_string(std::min(scroll+6,(int)ids.size()))+"/"+std::to_string(ids.size()),1,MINT);
  if(shown==0)text(24,120,"NO GAMES IN THIS GENRE YET",2,MUTED);
 } else if(screen==3){
  const auto&g=games[game];header("GAME DETAILS",g.name);rect(18,92,604,235,NAVY);outline(18,92,604,235,CYAN,3);text(34,110,g.name,2,WHITE,560);text(34,145,g.year+"  /  "+g.availability,1,MINT);text(34,174,clip(g.desc,76),1,MUTED,560);text(34,224,"SOURCE: "+g.source,1,CYAN,560);text(34,249,clip(g.url,82),1,WHITE,560);button(18,347,194,75,"SOURCE PAGE","OPEN OFFICIAL GAME SOURCE",selected==0);button(222,347,194,75,"INSTALL GAME","INSTALLER IN DEVELOPMENT",selected==1);button(426,347,196,75,"BACK","RETURN TO GAME LIST",selected==2);
 } else if(screen==4){header("MY GAMES","LOCAL LIBRARY INTEGRATION IS NOT YET CONNECTED");button(14,100,612,90,"NO INSTALLED GAMES","INSTALL ENGINE IS NOT PART OF THIS SOURCE BUILD",true);}
 else if(screen==5){header("PLATFORM NOT READY",platforms[platform].name+" / CATALOGUE NOT CONNECTED");rect(18,110,604,210,NAVY);outline(18,110,604,210,PINK,3);text(38,140,"THIS PLATFORM IS RESERVED",2,WHITE);text(38,180,"ITS CATALOGUE AND INSTALLER ARE NOT",1,MUTED);text(38,198,"IMPLEMENTED IN THIS BUILD.",1,MUTED);text(38,246,"SCUMMVM IS THE FIRST SUPPORTED PLATFORM.",1,CYAN);}
 else if(screen==6){header("SETTINGS","DISPLAY, BROWSER AND ACCOUNT PREFERENCES");button(18,91,604,61,"COLOUR SCHEME",amiga?"AMIGA NEON - PRESS B TO CHANGE":"C64 NEON - PRESS B TO CHANGE",selected==0);button(18,160,604,61,"WEB BROWSER","OPEN RETSURF - GAMEPAD-CONTROLLED WEB",selected==1);button(18,229,604,61,"ACCOUNT CONNECTIONS","GOG / STEAM / ITCH.IO / OTHER SOURCES",selected==2);button(18,298,604,61,"BACK","RETURN TO PLATFORMS",selected==3);}
 else if(screen==7){header("ACCOUNT CONNECTIONS","LINK YOUR EXISTING GAME LIBRARIES");const char* providers[]={"GOG.COM","STEAM","ITCH.IO","INTERNET ARCHIVE"};const char* details[]={"SECURE SIGN-IN - NOT CONNECTED","SECURE SIGN-IN - NOT CONNECTED","ACCOUNT LINKING - NOT CONNECTED","PUBLIC CATALOGUE SOURCES"};for(int i=0;i<4;i++)button(18,91+i*69,604,59,providers[i],details[i],selected==i);text(22,385,"NEVER ENTER YOUR ACCOUNT PASSWORD IN THIS APP.",1,MINT);text(22,403,"SECURE AUTHORISATION WILL BE ADDED IN A FUTURE UPDATE.",1,MUTED);}
 footer();SDL_RenderPresent(ren);
}
void back(){if(screen==3){screen=2;selected=0;}else if(screen==2){screen=0;selected=platform;scroll=0;}else if(screen==1||screen==5||screen==6){screen=0;selected=0;}else if(screen==7){screen=6;selected=1;}else if(screen==4){screen=0;selected=0;}}
void choose(){
 if(screen==0){if(selected==7){running=false;}else if(selected==6){screen=6;selected=0;}else{platform=selected;if(platform==0){genre=0;screen=2;selected=0;scroll=0;}else{screen=5;selected=0;}}}
 else if(screen==6){if(selected==0){amiga=!amiga;notice=amiga?"AMIGA NEON SELECTED":"C64 NEON SELECTED";}else if(selected==1){launchRetsurf();}else if(selected==2){screen=7;selected=0;}else back();}
 else if(screen==7){const char* p[]={"GOG SECURE SIGN-IN IS NOT IMPLEMENTED YET","STEAM SIGN-IN IS NOT IMPLEMENTED YET","ITCH.IO LINKING IS NOT IMPLEMENTED YET","INTERNET ARCHIVE SOURCES ARE PUBLIC"};notice=p[selected];}
 else if(screen==1){genre=selected;screen=2;selected=0;scroll=0;}
 else if(screen==2){auto ids=filteredGames();if(selected<(int)ids.size()){game=ids[scroll+selected];screen=3;selected=1;}}
 else if(screen==3){if(selected==0){if(SDL_VERSION_ATLEAST(2,0,14)){if(SDL_OpenURL(games[game].url.c_str())!=0)notice="URL OPEN FAILED - USE THE DISPLAYED LINK";}else notice="SDL 2.0.14+ REQUIRED TO OPEN URL";}else if(selected==1){notice="INSTALLER NOT READY - NO FILES HAVE BEEN CHANGED";}else{screen=2;selected=0;}}
}
void move(int dx,int dy){
 int n=screen==0?8:screen==1?12:screen==2?std::min(6,(int)filteredGames().size()):screen==3?3:screen==6?4:screen==7?4:1;
 int cols=(screen==0||screen==1)?2:1;int v=selected+(dy?dy*cols:dx);selected=std::max(0,std::min(n-1,v));
 if(screen==2){const int total=(int)filteredGames().size();if(dy>0&&selected==5&&scroll+6<total)scroll++;if(dy<0&&selected==0&&scroll>0)scroll--;}
}
int main(){
 if(!initSdl())return 2;
 if(!win)win=SDL_CreateWindow("KNULLI Game Store",SDL_WINDOWPOS_CENTERED,SDL_WINDOWPOS_CENTERED,640,480,SDL_WINDOW_SHOWN);
 ren=SDL_CreateRenderer(win,-1,SDL_RENDERER_ACCELERATED|SDL_RENDERER_PRESENTVSYNC);if(!ren)ren=SDL_CreateRenderer(win,-1,SDL_RENDERER_SOFTWARE);if(!ren)return 3;
 SDL_RenderSetLogicalSize(ren,640,480);SDL_RenderSetIntegerScale(ren,SDL_TRUE);
 SDL_GameController*pad=nullptr;for(int i=0;i<SDL_NumJoysticks();i++)if(SDL_IsGameController(i)){pad=SDL_GameControllerOpen(i);if(pad)break;}
 draw();
 while(running){SDL_Event e;while(SDL_WaitEvent(&e)){if(e.type==SDL_QUIT){running=false;break;}
  if(e.type==SDL_KEYDOWN){switch(e.key.keysym.sym){case SDLK_ESCAPE:case SDLK_BACKSPACE:back();break;case SDLK_UP:move(0,-1);break;case SDLK_DOWN:move(0,1);break;case SDLK_LEFT:move(-1,0);break;case SDLK_RIGHT:move(1,0);break;case SDLK_RETURN:case SDLK_SPACE:choose();break;case SDLK_TAB:amiga=!amiga;break;default:break;}draw();}
  if(e.type==SDL_CONTROLLERBUTTONDOWN){switch(e.cbutton.button){case SDL_CONTROLLER_BUTTON_DPAD_UP:move(0,-1);break;case SDL_CONTROLLER_BUTTON_DPAD_DOWN:move(0,1);break;case SDL_CONTROLLER_BUTTON_DPAD_LEFT:move(-1,0);break;case SDL_CONTROLLER_BUTTON_DPAD_RIGHT:move(1,0);break;case SDL_CONTROLLER_BUTTON_B:choose();break;case SDL_CONTROLLER_BUTTON_A:back();break;case SDL_CONTROLLER_BUTTON_START:if(screen==0){screen=6;selected=0;}else if(screen==6||screen==7)back();else amiga=!amiga;break;default:break;}draw();}
 }}
 closeSdl();return 0;
}