using System;
using System.Runtime.InteropServices;

// Only GUID_NULL, process-specific default session. Never opens endpoint-volume controls.
public sealed class TrainerSessionVolume : IDisposable {
    [ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class DeviceEnumerator {}
    [ComImport, Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IDevices {
        int EnumAudioEndpoints(int flow,int mask,out IntPtr devices);
        [PreserveSig] int GetDefaultAudioEndpoint(int flow,int role,out IDevice device);
    }
    [ComImport, Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IDevice {
        [PreserveSig] int Activate(ref Guid iid,int context,IntPtr parameters,[MarshalAs(UnmanagedType.IUnknown)] out object instance);
    }
    [ComImport, Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IManager {
        [PreserveSig] int GetAudioSessionControl(ref Guid session,int flags,out IntPtr control);
        [PreserveSig] int GetSimpleAudioVolume(ref Guid session,int flags,out IVolume volume);
    }
    [ComImport, Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IVolume {
        [PreserveSig] int SetMasterVolume(float volume,ref Guid context);
        [PreserveSig] int GetMasterVolume(out float volume);
        [PreserveSig] int SetMute([MarshalAs(UnmanagedType.Bool)]bool mute,ref Guid context);
        [PreserveSig] int GetMute([MarshalAs(UnmanagedType.Bool)]out bool mute);
    }
    object devices; IDevice device; IManager manager; IVolume volume;
    public TrainerSessionVolume() {
        devices=new DeviceEnumerator();
        Marshal.ThrowExceptionForHR(((IDevices)devices).GetDefaultAudioEndpoint(0,1,out device));
        var iid=typeof(IManager).GUID;object instance;
        Marshal.ThrowExceptionForHR(device.Activate(ref iid,23,IntPtr.Zero,out instance));manager=(IManager)instance;
        var session=Guid.Empty;
        Marshal.ThrowExceptionForHR(manager.GetSimpleAudioVolume(ref session,0,out volume));
    }
    public float Level {get {float value;Marshal.ThrowExceptionForHR(volume.GetMasterVolume(out value));return value;}}
    public bool Muted {get {bool value;Marshal.ThrowExceptionForHR(volume.GetMute(out value));return value;}}
    public void RestoreOwnSessionGain() {
        // Explicitly scoped to this worker's session, not the endpoint or any other process.
        if(Level<0.999f){var context=new Guid("A71A2C79-F8F6-4FAE-ABAE-5F34F8E26929");Marshal.ThrowExceptionForHR(volume.SetMasterVolume(1f,ref context));}
    }
    public void Dispose(){foreach(var value in new object[]{volume,manager,device,devices})if(value!=null && Marshal.IsComObject(value))Marshal.ReleaseComObject(value);}
}
