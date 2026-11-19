using System;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Security.Cryptography;
using System.Threading;
using System.Windows.Forms;

[assembly: AssemblyTitle("PR Workspace")]
[assembly: AssemblyProduct("PR Workspace")]
[assembly: AssemblyCompany("Aniruddho Roy")]
[assembly: AssemblyVersion("1.0.0.0")]

internal static class PortableLauncher
{
    [STAThread]
    private static int Main()
    {
        try
        {
            using (var payload = Assembly.GetExecutingAssembly().GetManifestResourceStream("workspace.zip"))
            {
                if (payload == null) throw new IOException("The application package is missing.");
                string version;
                using (var hash = SHA256.Create())
                    version = BitConverter.ToString(hash.ComputeHash(payload)).Replace("-", "").ToLowerInvariant();
                payload.Position = 0;

                var root = Path.GetFullPath(Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                    "PRWorkspace", "portable"));
                Directory.CreateDirectory(root);
                var cache = ChildPath(root, version);
                var executable = Path.Combine(cache, "application", "application.exe");

                using (var mutex = new Mutex(false, @"Local\PRWorkspace-" + version))
                {
                    bool locked = false;
                    try
                    {
                        try { locked = mutex.WaitOne(TimeSpan.FromMinutes(2)); }
                        catch (AbandonedMutexException) { locked = true; }
                        if (!locked) throw new IOException("Another copy is preparing the app. Please try again.");

                        if (!File.Exists(Path.Combine(cache, ".ready")) ||
                            !File.Exists(executable) ||
                            !File.Exists(Path.Combine(cache, "application", "runtime", "lib", "modules")))
                        {
                            var staging = ChildPath(root, version + "-" + Guid.NewGuid().ToString("N") + ".tmp");
                            try
                            {
                                using (var archive = new ZipArchive(payload, ZipArchiveMode.Read, true))
                                    archive.ExtractToDirectory(staging);
                                if (!File.Exists(Path.Combine(staging, "application", "application.exe")) ||
                                    !File.Exists(Path.Combine(staging, "application", "runtime", "lib", "modules")))
                                    throw new IOException("The application package is incomplete.");
                                File.WriteAllText(Path.Combine(staging, ".ready"), version);
                                if (Directory.Exists(cache)) Directory.Delete(ChildPath(root, version), true);
                                Directory.Move(ChildPath(root, Path.GetFileName(staging)), ChildPath(root, version));
                            }
                            finally
                            {
                                if (Directory.Exists(staging))
                                    Directory.Delete(ChildPath(root, Path.GetFileName(staging)), true);
                            }
                        }
                    }
                    finally
                    {
                        if (locked) mutex.ReleaseMutex();
                    }
                }

                Process.Start(new ProcessStartInfo
                {
                    FileName = executable,
                    WorkingDirectory = Path.GetDirectoryName(executable),
                    UseShellExecute = false
                });
            }
            return 0;
        }
        catch (Exception error)
        {
            MessageBox.Show("Could not start PR Workspace.\n\n" + error.Message,
                "PR Workspace", MessageBoxButtons.OK, MessageBoxIcon.Error);
            return 1;
        }
    }

    private static string ChildPath(string root, string name)
    {
        var path = Path.GetFullPath(Path.Combine(root, name));
        if (!path.StartsWith(root.TrimEnd(Path.DirectorySeparatorChar) + Path.DirectorySeparatorChar,
                StringComparison.OrdinalIgnoreCase))
            throw new IOException("Invalid application cache path.");
        return path;
    }
}
