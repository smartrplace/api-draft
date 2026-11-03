package org.ogema.util.controllerprovider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 
 * @author dnestle
 *
 * @param <C> controller class
 */
public class GenericControllerProvider<C> {
	protected final List<String> acceptedClassNames;
	private volatile C controller;
	
	private final Map<String, GenericExtensionProvider<C>> extProvidersOpen =
			Collections.synchronizedMap(new LinkedHashMap<String, GenericExtensionProvider<C> >());
	public Map<String, GenericExtensionProvider<C>> getExtProviders() {
		synchronized (extProvidersOpen) {
			return new LinkedHashMap<>(extProvidersOpen);
		}
	}

	public GenericControllerProvider(String acceptedClassName) {
		this.acceptedClassNames = Arrays.asList(new String[] {acceptedClassName});
	}
	public GenericControllerProvider(String... acceptedClassNames) {
		this.acceptedClassNames = Arrays.asList(acceptedClassNames);
	}
	public GenericControllerProvider(List<String> acceptedClassNames) {
		this.acceptedClassNames = acceptedClassNames;
	}

	/** Call this method as soon as controller as been set up by the providing application.<br>
	 * The extension providers are called outside of the lock: they usually perform their complete
	 * initialization in setController (e.g. building a WidgetApp). Holding the lock meanwhile blocks
	 * {@link #addExtProvider(GenericExtensionProvider)}, which is called by SCR while holding its own locks,
	 * and may cause a deadlock. Each provider is still called exactly once: either here or in addExtProvider.
	 */
	public void setController(C controller) {
		final List<GenericExtensionProvider<C>> toCall;
		synchronized (extProvidersOpen) {
			this.controller = controller;
			toCall = new ArrayList<>(extProvidersOpen.values());
			extProvidersOpen.clear();
		}
		for(GenericExtensionProvider<C> p: toCall) {
			p.setController(controller);
			System.out.println("SetController done for "+p.getClass());
		}
	}
	
	public void addExtProvider(GenericExtensionProvider<C> provider) {
		if(!acceptedClassNames.contains(provider.getClass().getName()))
    		return;
		final C controllerToSet;
		synchronized (extProvidersOpen) {
			controllerToSet = controller;
	    	if(controllerToSet == null)
	        	extProvidersOpen.put(provider.getClass().getName(), provider);
		}
		//see setController why this is called outside of the lock
		if(controllerToSet != null)
			provider.setController(controllerToSet);
    }
    public void removeExtProvider(GenericExtensionProvider<C> provider) {
    	extProvidersOpen.remove(provider.getClass().getName());
    }

}
