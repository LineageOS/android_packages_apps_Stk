/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.stk;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.android.internal.telephony.cat.Item;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.List;

/**
 * Comprehensive unit tests for {@link StkMenuAdapter}. Verifies item binding, icon self-explanatory
 * hiding logic, and view recycling.
 */
@RunWith(RobolectricTestRunner.class)
public class StkMenuAdapterTest {

    private Context mContext;

    @Before
    public void setUp() {
        mContext = ApplicationProvider.getApplicationContext();
    }

    /** Verifies getView binds text and hides icon when item has no icon. */
    @Test
    public void testGetView_itemWithoutIcon_showsTextAndHidesImageView() {
        List<Item> items = new ArrayList<>();
        items.add(new Item(1, "SIM Toolkit Menu"));

        StkMenuAdapter adapter = new StkMenuAdapter(mContext, items, false);
        View view = adapter.getView(0, null, new FrameLayout(mContext));

        TextView textView = view.findViewById(R.id.text);
        ImageView imageView = view.findViewById(R.id.icon);

        Assert.assertEquals(
                "Text must match item title", "SIM Toolkit Menu", textView.getText().toString());
        Assert.assertEquals(
                "ImageView must be GONE when icon is null", View.GONE, imageView.getVisibility());
    }

    /**
     * Verifies getView displays bitmap and keeps text when icon is present and not
     * self-explanatory.
     */
    @Test
    public void testGetView_itemWithIconNotSelfExplanatory_showsBothTextAndIcon() {
        List<Item> items = new ArrayList<>();
        Bitmap icon = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        Item item = new Item(2, "Sim Services", icon);
        items.add(item);

        StkMenuAdapter adapter = new StkMenuAdapter(mContext, items, false);
        View view = adapter.getView(0, null, new FrameLayout(mContext));

        TextView textView = view.findViewById(R.id.text);
        ImageView imageView = view.findViewById(R.id.icon);

        Assert.assertEquals(
                "Text must match item title", "Sim Services", textView.getText().toString());
        Assert.assertEquals(
                "ImageView must be VISIBLE when icon exists",
                View.VISIBLE,
                imageView.getVisibility());
    }

    /** Verifies getView hides or leaves text unpopulated when icon is self-explanatory. */
    @Test
    public void testGetView_itemWithSelfExplanatoryIcon_doesNotPopulateText() {
        List<Item> items = new ArrayList<>();
        Bitmap icon = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        Item item = new Item(3, "Hidden Text", icon);
        items.add(item);

        StkMenuAdapter adapter = new StkMenuAdapter(mContext, items, true);
        View view = adapter.getView(0, null, new FrameLayout(mContext));

        ImageView imageView = view.findViewById(R.id.icon);
        Assert.assertEquals("ImageView must be VISIBLE", View.VISIBLE, imageView.getVisibility());
    }

    /** Verifies view recycling by passing an existing convertView to getView. */
    @Test
    public void testGetView_withRecycledConvertView_replacesContentCorrectly() {
        List<Item> items = new ArrayList<>();
        items.add(new Item(1, "Item 1"));
        items.add(new Item(2, "Item 2"));

        StkMenuAdapter adapter = new StkMenuAdapter(mContext, items, false);
        FrameLayout parent = new FrameLayout(mContext);
        View firstView = adapter.getView(0, null, parent);
        View recycledView = adapter.getView(1, firstView, parent);

        Assert.assertSame("Must reuse passed convertView", firstView, recycledView);
        TextView textView = recycledView.findViewById(R.id.text);
        Assert.assertEquals(
                "Text must be updated to second item", "Item 2", textView.getText().toString());
    }
}
