; Script de instalador nativo para Windows — SIHC-PIURA
; Genera dist\SIHC-PIURA-1.0.0-Setup.exe envolviendo dist\SIHC-PIURA\

#define MyAppName "SIHC-PIURA"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "Ricardo Pingo - Universidad Nacional de Piura"
#define MyAppURL "https://github.com/rjosuep-coder/SIHC-PIURA_Sistema-de-Soporte-a-la-Decision-Hidro-Climatica-y-Alerta-Temprana"
#define MyAppExeName "SIHC-PIURA.exe"

[Setup]
AppId={{B4F8D2E1-6A3C-4E91-9D72-510C20260001}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName} {#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}
DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
OutputDir=dist
OutputBaseFilename=SIHC-PIURA-1.0.0-Setup
SetupIconFile=src\main\resources\icono_sihc.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "dist\SIHC-PIURA\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\{#MyAppExeName}"; Comment: "Sistema de Soporte a la Decision Hidro-Climatica y Alerta Temprana - Region Piura"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\{#MyAppExeName}"; Tasks: desktopicon; Comment: "Monitoreo Hidro-Climatico y Alerta Temprana de Piura"

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent
