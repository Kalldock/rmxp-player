/*
** sharedmidistate.h
**
** This file is part of mkxp.
**
** Copyright (C) 2014 Jonas Kulla <Nyocurio@gmail.com>
**
** mkxp is free software: you can redistribute it and/or modify
** it under the terms of the GNU General Public License as published by
** the Free Software Foundation, either version 2 of the License, or
** (at your option) any later version.
**
** mkxp is distributed in the hope that it will be useful,
** but WITHOUT ANY WARRANTY; without even the implied warranty of
** MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
** GNU General Public License for more details.
**
** You should have received a copy of the GNU General Public License
** along with mkxp.  If not, see <http://www.gnu.org/licenses/>.
*/

#ifndef SHAREDMIDISTATE_H
#define SHAREDMIDISTATE_H

#include <string.h>
#include "config.h"
#include "debugwriter.h"
#include "fluid-fun.h"

#include <assert.h>
#include <vector>
#include <string>

#define SYNTH_INIT_COUNT 2
#define SYNTH_SAMPLERATE 44100

struct Synth
{
	fluid_synth_t *synth;
	bool inUse;
};

struct SharedMidiState
{
	bool inited;
	std::vector<Synth> synths;
	const std::string &soundFont;
	fluid_settings_t *flSettings;

	SharedMidiState(const Config &conf)
	    : inited(false),
	      soundFont(conf.midi.soundFont)
	{}

	~SharedMidiState()
	{
		/* We might have initialized, but if the consecutive libfluidsynth
		 * load failed, no resources will have been allocated */
		if (!inited || !HAVE_FLUID)
			return;

		/* Synths first: they still use the settings (deleting the settings
		 * first crashes libfluidsynth 2.x at exit) */
		for (size_t i = 0; i < synths.size(); ++i)
		{
			assert(!synths[i].inUse);
			fluid.delete_synth(synths[i].synth);
		}

		fluid.delete_settings(flSettings);
	}

	void initIfNeeded(const Config &conf)
	{
		if (inited)
			return;

		inited = true;

		initFluidFunctions();

		if (!HAVE_FLUID)
			return;

		/* RMXP Player: log every step, so a crash in FluidSynth can be
		 * located from the device log; give up on MIDI instead of using
		 * a synth that could not be created */
		Debug() << "MIDI: FluidSynth loaded, soundfont:" << soundFont;
		flSettings = fluid.new_settings();
		if (!flSettings) {
			Debug() << "MIDI: new_fluid_settings failed, MIDI disabled";
			memset(&fluid, 0, sizeof(fluid));
			return;
		}
		fluid.settings_setnum(flSettings, "synth.gain", 1.0f);
		fluid.settings_setnum(flSettings, "synth.sample-rate", SYNTH_SAMPLERATE);
		fluid.settings_setint(flSettings, "synth.chorus.active", conf.midi.chorus);
		fluid.settings_setint(flSettings, "synth.reverb.active", conf.midi.reverb);

		for (size_t i = 0; i < SYNTH_INIT_COUNT; ++i) {
			if (!addSynth(false)) {
				Debug() << "MIDI: new_fluid_synth failed, MIDI disabled";
				memset(&fluid, 0, sizeof(fluid));
				return;
			}
		}
		Debug() << "MIDI: ready";
	}

	fluid_synth_t *allocateSynth()
	{
		assert(HAVE_FLUID);
		assert(inited);

		size_t i;

		for (i = 0; i < synths.size(); ++i)
			if (!synths[i].inUse)
				break;

		if (i < synths.size())
		{
			fluid_synth_t *syn = synths[i].synth;
			fluid.synth_system_reset(syn);
			synths[i].inUse = true;

			return syn;
		}
		else
		{
			return addSynth(true);
		}
	}

	void releaseSynth(fluid_synth_t *synth)
	{
		size_t i;

		for (i = 0; i < synths.size(); ++i)
			if (synths[i].synth == synth)
				break;

		assert(i < synths.size());

		synths[i].inUse = false;
	}

private:
	fluid_synth_t *addSynth(bool usedNow)
	{
		Debug() << "MIDI: creating synth";
		fluid_synth_t *syn = fluid.new_synth(flSettings);
		if (!syn)
			return 0;

		if (!soundFont.empty()) {
			Debug() << "MIDI: loading soundfont";
			int id = fluid.synth_sfload(syn, soundFont.c_str(), 1);
			Debug() << "MIDI: soundfont id" << id;
		}
		else
			Debug() << "Warning: No soundfont specified, sound might be mute";

		Synth synth;
		synth.inUse = usedNow;
		synth.synth = syn;
		synths.push_back(synth);

		return syn;
	}
};

#endif // SHAREDMIDISTATE_H
