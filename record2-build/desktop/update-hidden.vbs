Option Explicit
Dim fso, dir, node, shell, file
Set fso = CreateObject("Scripting.FileSystemObject")
dir = fso.GetParentFolderName(WScript.ScriptFullName)
Set file = fso.OpenTextFile(fso.BuildPath(dir, "node-path.txt"), 1)
node = Trim(file.ReadAll)
file.Close
Set shell = CreateObject("WScript.Shell")
shell.Run Chr(34) & node & Chr(34) & " " & Chr(34) & fso.BuildPath(dir, "record-updater.js") & Chr(34) & " --watch", 0, False
